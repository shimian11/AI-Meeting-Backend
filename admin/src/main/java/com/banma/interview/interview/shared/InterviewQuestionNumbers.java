package com.banma.interview.interview.shared;

import cn.hutool.core.util.StrUtil;

/**
 * 题号解析工具：统一题号归一化、追问判定、主问题号与追问序号解析。
 */
public final class InterviewQuestionNumbers {

    private InterviewQuestionNumbers() {
    }

    /**
     * 归一化题号：去空格并统一大写，纯数字与「主问题-F追问」格式去掉前导零。
     *
     * @return 归一化后的题号，空值返回 null
     */
    public static String normalize(String questionNumber) {
        // （1）空值返回 null，并统一去空格转大写
        if (StrUtil.isBlank(questionNumber)) {
            return null;
        }
        String normalized = questionNumber.trim().toUpperCase();
        // （2）纯数字题号去前导零，解析失败保留原串
        if (normalized.matches("\\d+")) {
            try {
                return String.valueOf(Integer.parseInt(normalized));
            } catch (Exception ex) {
                return normalized;
            }
        }
        // （3）追问格式分别规范化主问题号与追问序号
        if (normalized.matches("\\d+-F\\d+")) {
            String[] parts = normalized.split("-F");
            try {
                return Integer.parseInt(parts[0]) + "-F" + Integer.parseInt(parts[1]);
            } catch (Exception ex) {
                return normalized;
            }
        }
        return normalized;
    }

    /**
     * 判断是否为追问题号：归一化后必须严格匹配「主问题号-F追问序号」，大小写不敏感。
     */
    public static boolean isFollowUp(String questionNumber) {
        String normalized = normalize(questionNumber);
        return normalized != null && normalized.matches("\\d+-F\\d+");
    }

    /**
     * 按运行时状态判定是否为追问：状态优先，状态缺失时退回题号解析。
     *
     * @param followUpCount 当前题的追问序号（0 表示主问题）
     * @param questionNumber 当前题号
     * @return true 表示当前题是追问
     */
    public static boolean isFollowUpByState(Integer followUpCount, String questionNumber) {
        if (followUpCount == null) {
            return isFollowUp(questionNumber);
        }
        return followUpCount > 0;
    }

    /**
     * 判定状态信号与题号信号是否冲突（两个信号都存在且结论不同）。
     *
     * @param followUpCount 当前题的追问序号
     * @param questionNumber 当前题号
     * @return true 表示两个信号不一致，调用方应记录告警
     */
    public static boolean isSignalConflict(Integer followUpCount, String questionNumber) {
        return followUpCount != null && (followUpCount > 0) != isFollowUp(questionNumber);
    }

    /**
     * 取主问题号文本：追问取「-F」之前的部分，主问题原样返回。
     *
     * @return 主问题号文本，空值返回 null
     */
    public static String mainQuestionNumber(String questionNumber) {
        String normalized = normalize(questionNumber);
        if (normalized == null) {
            return null;
        }
        int separatorIndex = normalized.indexOf("-F");
        return separatorIndex > 0 ? normalized.substring(0, separatorIndex) : normalized;
    }

    /**
     * 取主问题序号：把主问题号文本解析为正整数，非法或非正数返回 null。
     */
    public static Integer mainQuestionNo(String questionNumber) {
        String mainQuestionNumber = mainQuestionNumber(questionNumber);
        if (StrUtil.isBlank(mainQuestionNumber)) {
            return null;
        }
        try {
            int parsed = Integer.parseInt(mainQuestionNumber);
            return parsed > 0 ? parsed : null;
        } catch (Exception ex) {
            return null;
        }
    }

    /**
     * 取追问序号：非追问题号或序号非法时返回 0。
     */
    public static int followUpCount(String questionNumber) {
        // （1）非追问格式直接返回 0
        if (!isFollowUp(questionNumber)) {
            return 0;
        }
        // （2）截取「-F」之后的数字作为追问序号
        String normalized = normalize(questionNumber);
        int separatorIndex = normalized.indexOf("-F");
        if (separatorIndex < 0 || separatorIndex + 2 >= normalized.length()) {
            return 0;
        }
        try {
            return Math.max(Integer.parseInt(normalized.substring(separatorIndex + 2).trim()), 0);
        } catch (Exception ex) {
            return 0;
        }
    }
}
