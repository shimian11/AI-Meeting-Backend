package com.banma.interview.interview.flow.session;

import com.banma.interview.agent.service.AgentFileAssetService;
import com.banma.interview.interview.application.flow.InterviewFlowStateMachine;
import com.banma.interview.interview.application.runtime.InterviewSessionRuntimeRehydrateService;
import com.banma.interview.interview.flow.answer.InterviewAnswerPipeline;
import com.banma.interview.interview.flow.answer.InterviewQuestionLockService;
import com.banma.interview.interview.infrastructure.client.BanmaAgentClient;
import com.banma.interview.interview.infrastructure.client.dto.QuestionOfficerReqDTO;
import com.banma.interview.interview.infrastructure.client.dto.QuestionOfficerRespDTO;
import com.banma.interview.interview.service.InterviewQuestionCacheService;
import com.banma.interview.interview.service.InterviewQuestionService;
import com.banma.interview.interview.service.InterviewSessionService;
import com.banma.interview.storage.infrastructure.ResumeStorageRefService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 出题编排的落库契约测试。
 *
 * <p>覆盖两个曾经出过错、且出错时不会报错只会写脏数据的点：</p>
 * <ul>
 *   <li>建议列表误传成题目列表（suggestions 与 questions 同值）</li>
 *   <li>简历地址落库存预签名 URL 而不是对象键</li>
 * </ul>
 */
class InterviewAgentOrchestrationServiceTest {

    private static final String SESSION_ID = "s-1";
    private static final String USER_NAME = "164114497@qq.com";
    private static final String OBJECT_KEY = "resume/202612/a.pdf";
    private static final String STORAGE_REF = "minio://banma-resume/" + OBJECT_KEY;

    /** 出题响应：2 道题 + 2 条简历建议（两者内容必须能区分，否则断言无意义） */
    private static QuestionOfficerRespDTO response() {
        QuestionOfficerRespDTO response = new QuestionOfficerRespDTO();
        response.setTraceId("trace-1");
        response.setIntent("GENERATE");
        response.setQuestions(List.of("题目一", "题目二"));
        response.setResumeSuggest(List.of("建议一", "建议二"));
        response.setQuestionsSource("resume_only");
        return response;
    }

    private static InterviewAgentOrchestrationService service(
            InterviewQuestionCacheService cacheService,
            InterviewFlowStateMachine flowStateMachine,
            InterviewQuestionService questionService,
            BanmaAgentClient agentClient,
            InterviewSessionService sessionService,
            ResumeStorageRefService refService,
            AgentFileAssetService fileAssetService) {
        return new InterviewAgentOrchestrationService(
                cacheService,
                mock(InterviewAnswerPipeline.class),
                flowStateMachine,
                mock(InterviewQuestionLockService.class),
                mock(InterviewSessionRuntimeRehydrateService.class),
                questionService,
                agentClient,
                sessionService,
                refService,
                fileAssetService);
    }

    /**
     * 建议列表必须来自 resume_suggest，不能是题目。
     *
     * <p>回归背景：第 6 个实参曾写成 {@code response.getQuestions()}，
     * 结果 Mongo 的 suggestions/suggestionsJson 与 questions 逐字相同，
     * Redis 冷启动从 DB 回补后「简历建议」会显示成题目。</p>
     */
    @Test
    void shouldPersistResumeSuggestAsSuggestions() {
        InterviewQuestionCacheService cacheService = mock(InterviewQuestionCacheService.class);
        InterviewFlowStateMachine flowStateMachine = mock(InterviewFlowStateMachine.class);
        InterviewQuestionService questionService = mock(InterviewQuestionService.class);
        BanmaAgentClient agentClient = mock(BanmaAgentClient.class);
        ResumeStorageRefService refService = mock(ResumeStorageRefService.class);

        QuestionOfficerReqDTO request = new QuestionOfficerReqDTO();
        request.setSessionId(SESSION_ID);
        request.setResumeUrl("http://127.0.0.1:9000/banma-resume/" + OBJECT_KEY + "?X-Amz-Signature=x");

        when(agentClient.runQuestionOfficer(any())).thenReturn(response());
        when(refService.toStorageRef(anyString())).thenReturn(STORAGE_REF);

        service(cacheService, flowStateMachine, questionService, agentClient,
                mock(InterviewSessionService.class), refService, mock(AgentFileAssetService.class))
                .runQuestionOfficer(request, USER_NAME, 1L);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<String>> questionsCaptor = ArgumentCaptor.forClass(List.class);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<String>> suggestionsCaptor = ArgumentCaptor.forClass(List.class);

        verify(questionService).upsertStructuredExtraction(
                eq(SESSION_ID),
                eq(USER_NAME),
                isNull(),
                eq(STORAGE_REF),
                questionsCaptor.capture(),
                suggestionsCaptor.capture(),
                isNull(),
                isNull(),
                any(Map.class));

        assertEquals(List.of("题目一", "题目二"), questionsCaptor.getValue());
        assertEquals(List.of("建议一", "建议二"), suggestionsCaptor.getValue());
    }

    /**
     * 传了 resume_asset_id 时：给 Python 的是现签地址，落库的是对象键。
     *
     * <p>回归背景：把 7 天有效的预签名 URL 直接落库，过期后报告预览与会话恢复拿死链（K35）。</p>
     */
    @Test
    void shouldSendFreshUrlToPythonButPersistStorageRef() {
        InterviewQuestionCacheService cacheService = mock(InterviewQuestionCacheService.class);
        InterviewFlowStateMachine flowStateMachine = mock(InterviewFlowStateMachine.class);
        InterviewQuestionService questionService = mock(InterviewQuestionService.class);
        BanmaAgentClient agentClient = mock(BanmaAgentClient.class);
        ResumeStorageRefService refService = mock(ResumeStorageRefService.class);
        AgentFileAssetService fileAssetService = mock(AgentFileAssetService.class);

        QuestionOfficerReqDTO request = new QuestionOfficerReqDTO();
        request.setSessionId(SESSION_ID);
        request.setResumeAssetId("2011000000000000001");

        when(fileAssetService.requireResumeStorageRef(2011000000000000001L, USER_NAME)).thenReturn(STORAGE_REF);
        when(refService.toAccessibleUrl(STORAGE_REF)).thenReturn("http://127.0.0.1:9000/signed?sig=new");
        when(agentClient.runQuestionOfficer(any())).thenAnswer(invocation -> {
            // 断言「发给 Python 的是现签地址」必须在调用当下取，调用返回后会被改回对象键
            QuestionOfficerReqDTO sent = invocation.getArgument(0);
            assertEquals("http://127.0.0.1:9000/signed?sig=new", sent.getResumeUrl());
            return response();
        });

        service(cacheService, flowStateMachine, questionService, agentClient,
                mock(InterviewSessionService.class), refService, fileAssetService)
                .runQuestionOfficer(request, USER_NAME, 1L);

        verify(questionService).upsertStructuredExtraction(
                eq(SESSION_ID), eq(USER_NAME), isNull(), eq(STORAGE_REF),
                any(), any(), isNull(), isNull(), any(Map.class));
        // 落库后请求对象上的地址必须是对象键，不能被预签名 URL 覆盖回去
        assertEquals(STORAGE_REF, request.getResumeUrl());
    }
}
