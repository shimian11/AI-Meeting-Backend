package com.banma.interview.interview.flow.answer;

import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 追问服务：优先用评分官题干，缺失时用遗漏要点兜底，两者都没有才返回空结果。
 */
class InterviewFollowUpServiceTest {

    private final InterviewFollowUpService service = new InterviewFollowUpService();

    @Test
    void shouldUseAiFollowUpQuestionWhenPresent() {
        InterviewFollowUpService.FollowUpQuestionResult result = service.generateFollowUpQuestion(
                "s-1", "r-1", "1", "题目", "答案",
                "能否说说 Redis 的持久化方式", List.of("RDB 机制"), 0, 2);

        assertTrue(result.hasQuestion());
        assertEquals("1-F1", result.getQuestionNumber());
        assertEquals("能否说说 Redis 的持久化方式?", result.getQuestionContent());
    }

    @Test
    void shouldBuildFromMissingPointsWhenAiQuestionMissing() {
        InterviewFollowUpService.FollowUpQuestionResult result = service.generateFollowUpQuestion(
                "s-2", "r-2", "3", "题目", "答案",
                null, List.of("RDB 与 AOF 的区别", "持久化配置"), 1, 2);

        assertTrue(result.hasQuestion());
        assertEquals("3-F2", result.getQuestionNumber());
        assertTrue(result.getQuestionContent().contains("RDB 与 AOF 的区别"));
        assertTrue(result.getQuestionContent().endsWith("?"));
    }

    @Test
    void shouldReturnEmptyWhenNoQuestionAndNoMissingPoints() {
        InterviewFollowUpService.FollowUpQuestionResult result = service.generateFollowUpQuestion(
                "s-3", "r-3", "1", "题目", "答案",
                "none", Collections.emptyList(), 0, 2);

        assertFalse(result.hasQuestion());
    }

    @Test
    void shouldReturnEmptyWhenFollowUpLimitReached() {
        InterviewFollowUpService.FollowUpQuestionResult result = service.generateFollowUpQuestion(
                "s-4", "r-4", "1-F2", "题目", "答案",
                "能再具体说说吗", List.of("要点"), 2, 2);

        assertFalse(result.hasQuestion());
    }
}
