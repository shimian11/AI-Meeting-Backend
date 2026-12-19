package com.banma.interview.interview.shared;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 题号语法的唯一实现：大小写不敏感、追问必须严格匹配「主问题号-F追问序号」。
 */
class InterviewQuestionNumbersTest {

    @Test
    void shouldNormalizeCaseAndLeadingZeros() {
        assertEquals("3", InterviewQuestionNumbers.normalize(" 003 "));
        assertEquals("3-F1", InterviewQuestionNumbers.normalize("3-f01"));
        assertNull(InterviewQuestionNumbers.normalize("  "));
    }

    @Test
    void shouldTreatCaseInsensitiveFollowUpAsFollowUp() {
        assertTrue(InterviewQuestionNumbers.isFollowUp("3-f1"));
        assertTrue(InterviewQuestionNumbers.isFollowUp(" 3-F2 "));
    }

    @Test
    void shouldRejectMalformedFollowUpNumbers() {
        assertFalse(InterviewQuestionNumbers.isFollowUp("3"));
        assertFalse(InterviewQuestionNumbers.isFollowUp("3-F1x"));
        assertFalse(InterviewQuestionNumbers.isFollowUp("F1-3"));
        assertFalse(InterviewQuestionNumbers.isFollowUp(null));
    }

    @Test
    void shouldResolveMainQuestionAndFollowUpCount() {
        assertEquals(3, InterviewQuestionNumbers.mainQuestionNo("3-f2"));
        assertEquals("3", InterviewQuestionNumbers.mainQuestionNumber("3-F2"));
        assertEquals(2, InterviewQuestionNumbers.followUpCount("3-F2"));
        assertEquals(0, InterviewQuestionNumbers.followUpCount("3"));
        assertNull(InterviewQuestionNumbers.mainQuestionNo("abc"));
    }

    @Test
    void shouldPreferStateOverQuestionNumberFormat() {
        // 状态说追问、题号格式非标准：按状态判为追问
        assertTrue(InterviewQuestionNumbers.isFollowUpByState(1, "3-F1x"));
        // 状态说主问题、题号却是追问格式：按状态判为主问题
        assertFalse(InterviewQuestionNumbers.isFollowUpByState(0, "3-F1"));
    }

    @Test
    void shouldFallbackToQuestionNumberWhenStateMissing() {
        assertTrue(InterviewQuestionNumbers.isFollowUpByState(null, "3-F1"));
        assertFalse(InterviewQuestionNumbers.isFollowUpByState(null, "3"));
    }

    @Test
    void shouldDetectSignalConflictOnlyWhenBothSignalsExist() {
        assertTrue(InterviewQuestionNumbers.isSignalConflict(1, "3"));
        assertTrue(InterviewQuestionNumbers.isSignalConflict(0, "3-F1"));
        assertFalse(InterviewQuestionNumbers.isSignalConflict(1, "3-F1"));
        assertFalse(InterviewQuestionNumbers.isSignalConflict(null, "3"));
    }
}
