package com.banma.interview.interview.flow.answer;

import cn.hutool.core.util.StrUtil;
import com.banma.interview.interview.shared.InterviewQuestionNumbers;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 面试追问服务：拿评分官给出的 follow_up_question 作为追问内容，按次数上限裁决。
 *
 * 不再调用任何 AI：评分官在评分时已针对本次答案生成追问建议；
 * 评分官没给题干时，用遗漏要点拼一句兜底追问（避免静默回落主问题）
 */

@Service
@Slf4j
public class InterviewFollowUpService {

    /**
     * 生成追问问题：检查追问次数上限后，用评分官给出的追问建议作为题干。
     *
     * @param fallbackFollowUpQuestion 评分官给出的追问建议（可空）
     * @param missingPoints            评分官给出的遗漏要点；无追问建议时用第一条拼兜底追问
     * @param maxFollowUp 追问上限，由规则决策给出（正数）；本服务不再自设默认值，
     *                    否则改 yaml 的 default-max-follow-up 不会生效（K26）
     * @return 追问结果；超过上限或无可用的追问内容时返回空结果
     */
    public FollowUpQuestionResult generateFollowUpQuestion(
            String sessionId,
            String requestId,
            String currentQuestionNumber,
            String currentQuestion,
            String answerContent,
            String fallbackFollowUpQuestion,
            List<String> missingPoints,
            Integer currentFollowUpCount,
            int maxFollowUp) {

        // （1）先做追问次数兜底，超过上限直接停止追问。
        int safeCurrentFollowUpCount = Math.max(0, currentFollowUpCount == null ? 0 : currentFollowUpCount);
        if (safeCurrentFollowUpCount >= maxFollowUp) {
            return FollowUpQuestionResult.empty();
        }

        // （2）计算主问题编号与本次追问题号。
        String mainQuestionNumber = InterviewQuestionNumbers.mainQuestionNumber(currentQuestionNumber);
        String questionNumber = buildFollowUpQuestionNumber(mainQuestionNumber, safeCurrentFollowUpCount + 1);
        if (StrUtil.isBlank(questionNumber)) {
            return FollowUpQuestionResult.empty();
        }

        // （3）题干优先用评分官给出的追问建议；没有时用遗漏要点兜底，仍没有才返回空结果
        String questionContent = sanitizeFollowUpQuestion(fallbackFollowUpQuestion);
        if (StrUtil.isBlank(questionContent)) {
            questionContent = buildFollowUpFromMissingPoints(missingPoints);
        }
        if (StrUtil.isBlank(questionContent)) {
            return FollowUpQuestionResult.empty();
        }

        return new FollowUpQuestionResult(questionNumber, questionContent, safeCurrentFollowUpCount + 1);
    }

    /**
     * 用遗漏要点中的第一条拼兜底追问（如「你刚才的回答没有提到「X」，能展开讲讲吗」）。
     */
    private String buildFollowUpFromMissingPoints(List<String> missingPoints) {
        if (missingPoints == null || missingPoints.isEmpty()) {
            return null;
        }
        for (String point : missingPoints) {
            if (StrUtil.isNotBlank(point)) {
                return sanitizeFollowUpQuestion("你刚才的回答没有提到「" + point.trim() + "」，能展开讲讲吗");
            }
        }
        return null;
    }

    /**
     * 清洗追问文本：过滤无效占位值、补问号并截断到 100 字。
     *
     * <p>流水线与追问服务共用这一份实现，避免两处规则漂移。</p>
     */
    static String sanitizeFollowUpQuestion(String question) {
        // （1）空值直接返回
        if (StrUtil.isBlank(question)) {
            return null;
        }
        // （2）过滤 none/null/N/A 等无效占位值
        String normalized = question.trim();
        if ("none".equalsIgnoreCase(normalized)
                || "null".equalsIgnoreCase(normalized)
                || "N/A".equalsIgnoreCase(normalized)
                || "-".equals(normalized)
                || "__FINISH__".equalsIgnoreCase(normalized)) {
            return null;
        }
        if (!normalized.endsWith("?")) {
            normalized = normalized + "?";
        }
        // （3）统一截断长度，避免追问过长
        return StrUtil.subPre(normalized, 100);
    }

    /**
     * 按“主问题号-F追问次数”拼接追问题号。
     */
    private String buildFollowUpQuestionNumber(String mainQuestionNumber, int followUpCount) {
        if (StrUtil.isBlank(mainQuestionNumber) || followUpCount <= 0) {
            return null;
        }
        return mainQuestionNumber + "-F" + followUpCount;
    }

    /**
     * 追问生成结果：追问题号、追问内容与当前追问次数。
     */
    @Getter
    public static final class FollowUpQuestionResult {
        /** 题号 */
        private final String questionNumber;
        /** 题干内容 */
        private final String questionContent;
        /** 当前主问题已追问次数 */
        private final Integer followUpCount;

        private FollowUpQuestionResult(String questionNumber, String questionContent, Integer followUpCount) {
            this.questionNumber = questionNumber;
            this.questionContent = questionContent;
            this.followUpCount = followUpCount;
        }

        public static FollowUpQuestionResult empty() {
            return new FollowUpQuestionResult(null, null, 0);
        }

        /**
         * 是否成功生成可用的追问（题号与内容均非空）。
         */
        public boolean hasQuestion() {
            return StrUtil.isNotBlank(questionNumber) && StrUtil.isNotBlank(questionContent);
        }
    }
}


