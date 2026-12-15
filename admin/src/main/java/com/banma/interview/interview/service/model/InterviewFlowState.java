package com.banma.interview.interview.service.model;

import com.banma.interview.interview.shared.InterviewQuestionNumbers;
import lombok.Data;

/**
 * Redis中缓存的面试流状态
 */
@Data
public class InterviewFlowState {

    /** 流程状态（如 COMPLETED 表示全部题目已答完） */
    private String status;

    /** 当前题目游标位置（从0开始） */
    private Integer currentIndex;

    /** 当前题号（如 "Q3" 或 "3-F1" 追问题） */
    private String currentQuestionNumber;

    /** 面试题目总数 */
    private Integer totalQuestions;

    /** 当前追问次数 */
    private Integer followUpCount;

    /** 乐观锁版本号 */
    private Integer version;

    /** 判断当前面试流程是否已完成 */
    public boolean isCompleted() {
        return InterviewFlowStatus.from(status) == InterviewFlowStatus.COMPLETED;
    }

    /**
     * 构造初始流程：处于提问态、下标为 0、指向第 1 题。
     */
    public static InterviewFlowState initial(int totalQuestions) {
        // （1）填充初始流程字段
        InterviewFlowState flow = new InterviewFlowState();
        flow.setStatus(InterviewFlowStatus.ASKING.name());
        flow.setCurrentIndex(0);
        flow.setCurrentQuestionNumber(totalQuestions > 0 ? "1" : null);
        flow.setTotalQuestions(totalQuestions);
        flow.setFollowUpCount(0);
        flow.setVersion(1);
        return flow;
    }

    /**
     * 构造完成态流程：下标等于题目总数、无当前题号。
     */
    public static InterviewFlowState completed(int totalQuestions) {
        // （1）填充完成态流程字段
        InterviewFlowState flow = new InterviewFlowState();
        flow.setStatus(InterviewFlowStatus.COMPLETED.name());
        flow.setCurrentIndex(Math.max(totalQuestions, 0));
        flow.setCurrentQuestionNumber(null);
        flow.setTotalQuestions(Math.max(totalQuestions, 0));
        flow.setFollowUpCount(0);
        flow.setVersion(1);
        return flow;
    }

    /**
     * 按题号构造流程状态：判断是否为追问，并推导当前下标与追问次数。
     */
    public static InterviewFlowState forQuestion(String questionNumber, int totalQuestions) {
        // （1）先由题号派生追问次数，再按次数决定状态：保证 status 与 followUpCount 同源
        int followUpCount = InterviewQuestionNumbers.followUpCount(questionNumber);
        InterviewFlowState flow = new InterviewFlowState();
        Integer mainQuestionNo = InterviewQuestionNumbers.mainQuestionNo(questionNumber);
        flow.setStatus(followUpCount > 0
                ? InterviewFlowStatus.FOLLOW_UP.name()
                : InterviewFlowStatus.ASKING.name());
        // （2）填充下标、题号、题目总数与追问次数
        flow.setCurrentIndex(mainQuestionNo == null ? 0 : Math.max(mainQuestionNo - 1, 0));
        flow.setCurrentQuestionNumber(InterviewQuestionNumbers.normalize(questionNumber));
        flow.setTotalQuestions(Math.max(totalQuestions, 0));
        flow.setFollowUpCount(followUpCount);
        flow.setVersion(1);
        return flow;
    }
}