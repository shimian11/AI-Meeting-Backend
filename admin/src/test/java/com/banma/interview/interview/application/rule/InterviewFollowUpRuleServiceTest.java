package com.banma.interview.interview.application.rule;

import com.banma.interview.interview.config.InterviewRuleEngineConfiguration;
import com.yomahub.liteflow.core.FlowExecutor;
import com.yomahub.liteflow.flow.LiteflowResponse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;

class InterviewFollowUpRuleServiceTest {

    @Test
    void shouldAlwaysUseDefaultChainAndUseLiteFlowDecision() {
        FlowExecutor flowExecutor = mock(FlowExecutor.class);
        InterviewRuleEngineConfiguration configuration = defaultConfiguration();
        InterviewFollowUpRuleService service = spy(new InterviewFollowUpRuleService(flowExecutor, configuration));

        LiteflowResponse response = mock(LiteflowResponse.class);
        when(response.isSuccess()).thenReturn(true);
        doAnswer(invocation -> {
            InterviewFollowUpRuleContext context = invocation.getArgument(1);
            context.markNeedFollowUp("AI_SUGGESTED", "follow-up suggested by ai result");
            return response;
        }).when(service).executeChain(anyString(), any(InterviewFollowUpRuleContext.class));

        InterviewFollowUpRuleContext context = new InterviewFollowUpRuleContext();
        context.setSessionId("s-1");
        context.setFollowUpCount(0);
        context.setFollowUpNeededFromAi(true);

        InterviewFollowUpRuleDecision decision = service.decide(context);

        assertTrue(decision.isNeedFollowUp());
        assertEquals("default_followup_chain", decision.getChainId());
        assertEquals("AI_SUGGESTED", decision.getReasonCode());
        assertFalse(decision.isFallback());
    }

    @Test
    void shouldFallbackWhenLiteFlowThrowsAndFailOpenEnabled() {
        FlowExecutor flowExecutor = mock(FlowExecutor.class);
        InterviewRuleEngineConfiguration configuration = defaultConfiguration();
        configuration.setFailOpen(true);
        InterviewFollowUpRuleService service = spy(new InterviewFollowUpRuleService(flowExecutor, configuration));
        doThrow(new RuntimeException("boom")).when(service).executeChain(anyString(), any(InterviewFollowUpRuleContext.class));

        InterviewFollowUpRuleContext context = new InterviewFollowUpRuleContext();
        context.setSessionId("s-2");
        context.setFollowUpCount(0);
        context.setFollowUpNeededFromAi(true);

        InterviewFollowUpRuleDecision decision = service.decide(context);

        assertTrue(decision.isFallback());
        assertTrue(decision.isNeedFollowUp());
        assertEquals("AI_SUGGESTED", decision.getReasonCode());
    }

    @Test
    void shouldKeepNoFollowUpWhenChainMarksNoTrigger() {
        FlowExecutor flowExecutor = mock(FlowExecutor.class);
        InterviewRuleEngineConfiguration configuration = defaultConfiguration();
        InterviewFollowUpRuleService service = spy(new InterviewFollowUpRuleService(flowExecutor, configuration));

        LiteflowResponse response = mock(LiteflowResponse.class);
        when(response.isSuccess()).thenReturn(true);
        doAnswer(invocation -> {
            InterviewFollowUpRuleContext context = invocation.getArgument(1);
            context.markNoFollowUp("NO_RULE_TRIGGER", "no follow-up trigger matched");
            return response;
        }).when(service).executeChain(anyString(), any(InterviewFollowUpRuleContext.class));

        InterviewFollowUpRuleContext context = new InterviewFollowUpRuleContext();
        context.setSessionId("s-3");
        context.setFollowUpCount(0);

        InterviewFollowUpRuleDecision decision = service.decide(context);

        assertEquals("default_followup_chain", decision.getChainId());
        assertFalse(decision.isNeedFollowUp());
        assertFalse(decision.isFallback());
    }

    @Test
    void shouldThrowWhenLiteFlowThrowsAndFailOpenDisabled() {
        FlowExecutor flowExecutor = mock(FlowExecutor.class);
        InterviewRuleEngineConfiguration configuration = defaultConfiguration();
        configuration.setFailOpen(false);
        InterviewFollowUpRuleService service = spy(new InterviewFollowUpRuleService(flowExecutor, configuration));
        doThrow(new RuntimeException("boom")).when(service).executeChain(anyString(), any(InterviewFollowUpRuleContext.class));

        InterviewFollowUpRuleContext context = new InterviewFollowUpRuleContext();
        context.setSessionId("s-4");
        context.setFollowUpCount(0);
        context.setFollowUpNeededFromAi(true);

        assertThrows(IllegalStateException.class, () -> service.decide(context));
    }

    /**
     * 多处命中时原因码要叠加，而不是被链首的 AI_SUGGESTED 独占（K28）。
     */
    @Test
    void shouldCombineReasonCodesWhenMultipleRulesHit() {
        InterviewFollowUpRuleContext context = new InterviewFollowUpRuleContext();
        context.setSessionId("s-5");

        context.markNeedFollowUp("AI_SUGGESTED", "follow-up suggested by ai result");
        context.markNeedFollowUp("MISSING_POINTS", "missing points or follow-up hint detected");

        assertEquals("AI_SUGGESTED+MISSING_POINTS", context.getDecision().getReasonCode());
        assertTrue(context.getDecision().isNeedFollowUp());
    }

    /**
     * 兜底路径同样执行「答得很差（低于低分阈值）不追问」守卫。
     */
    @Test
    void shouldNotFollowUpWhenAnswerTooPoorInFallback() {
        FlowExecutor flowExecutor = mock(FlowExecutor.class);
        InterviewRuleEngineConfiguration configuration = defaultConfiguration();
        configuration.setFailOpen(true);
        InterviewFollowUpRuleService service = spy(new InterviewFollowUpRuleService(flowExecutor, configuration));
        doThrow(new RuntimeException("boom")).when(service).executeChain(anyString(), any(InterviewFollowUpRuleContext.class));

        InterviewFollowUpRuleContext context = new InterviewFollowUpRuleContext();
        context.setSessionId("s-6");
        context.setFollowUpCount(0);
        context.setFollowUpNeededFromAi(true);
        context.setScore(20);

        InterviewFollowUpRuleDecision decision = service.decide(context);

        assertTrue(decision.isFallback());
        assertFalse(decision.isNeedFollowUp());
        assertEquals("ANSWER_TOO_POOR", decision.getReasonCode());
    }

    /**
     * 低分边界：40 分不算答得很差，仍可追问；只有低于 40 才被守卫否决。
     */
    @Test
    void shouldKeepFollowUpAtLowScoreBoundaryInFallback() {
        FlowExecutor flowExecutor = mock(FlowExecutor.class);
        InterviewRuleEngineConfiguration configuration = defaultConfiguration();
        configuration.setFailOpen(true);
        InterviewFollowUpRuleService service = spy(new InterviewFollowUpRuleService(flowExecutor, configuration));
        doThrow(new RuntimeException("boom")).when(service).executeChain(anyString(), any(InterviewFollowUpRuleContext.class));

        InterviewFollowUpRuleContext context = new InterviewFollowUpRuleContext();
        context.setSessionId("s-7");
        context.setFollowUpCount(0);
        context.setFollowUpNeededFromAi(true);
        context.setScore(40);

        InterviewFollowUpRuleDecision decision = service.decide(context);

        assertTrue(decision.isNeedFollowUp());
        assertEquals("AI_SUGGESTED", decision.getReasonCode());
    }

    /**
     * 追问上限只认配置：改 yaml 后，服务层取到的值必须跟着变（K26）。
     */
    @Test
    void shouldResolveMaxFollowUpFromConfiguration() {
        InterviewRuleEngineConfiguration configuration = defaultConfiguration();
        configuration.setDefaultMaxFollowUp(5);
        InterviewFollowUpRuleService service = new InterviewFollowUpRuleService(mock(FlowExecutor.class), configuration);

        assertEquals(5, service.defaultMaxFollowUp());
    }

    private InterviewRuleEngineConfiguration defaultConfiguration() {
        InterviewRuleEngineConfiguration configuration = new InterviewRuleEngineConfiguration();
        configuration.setEnable(true);
        configuration.setFailOpen(true);
        configuration.setRuleVersion("v1.0.0");
        configuration.setDefaultChainId("default_followup_chain");
        configuration.setDefaultMaxFollowUp(2);
        configuration.setDefaultLowScoreThreshold(40);
        return configuration;
    }

}
