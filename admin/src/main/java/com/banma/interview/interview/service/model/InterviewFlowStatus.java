package com.banma.interview.interview.service.model;

/**
 * 面试流程状态：flow 状态机迁移校验与持久化取值共用这一份定义。
 */
public enum InterviewFlowStatus {
    INIT,
    ASKING,
    EVALUATING,
    FOLLOW_UP,
    COMPLETED;

    /**
     * 宽松解析状态字符串：去空格转大写后匹配，未知值或空值回退
     */
    public static InterviewFlowStatus from(String rawStatus) {
        if (rawStatus == null) {
            return INIT;
        }
        try {
            return InterviewFlowStatus.valueOf(rawStatus.trim().toUpperCase());
        } catch (Exception ex) {
            return INIT;
        }
    }
}
