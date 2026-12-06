package com.banma.interview.agent.application;

import java.util.Arrays;
import java.util.List;

/**
 * 业务场景枚举：把「业务要一个 AI 角色」翻译成「用哪个智能体配置」。
 */
public enum BusinessAgentScene {

    /** 通用对话 */
    GENERAL_AGENT_CHAT("general-agent-chat", "通用智能体"),
    /** 每题评分 */
    INTERVIEW_ANSWER_EVALUATION("interview-answer-evaluation", "用户答案评分官", "面试答案评分官"),
    /** 神态分析 */
    INTERVIEW_DEMEANOR("interview-demeanor", "神态分析官", "神态评分面试官", "表情分析面试官"),
    /** 面试提问官：建会话时绑定的「面试官身份」 */
    INTERVIEW_QUESTION_ASKING("interview-question-asking", "面试提问官");

    /** 场景键（落日志与错误信息用，不落库） */
    private final String code;

    /** 默认智能体名称（与 yaml 默认值一致） */
    private final String defaultAgentName;

    /** 候选名称：配置名未命中时依次兜底（兼容历史命名） */
    private final List<String> candidateAgentNames;

    BusinessAgentScene(String code, String defaultAgentName, String... aliasAgentNames) {
        this.code = code;
        this.defaultAgentName = defaultAgentName;
        this.candidateAgentNames = Arrays.asList(buildCandidateNames(defaultAgentName, aliasAgentNames));
    }

    /**
     * 场景键。
     *
     * @return 英文场景键
     */
    public String getCode() {
        return code;
    }

    /**
     * 默认智能体名称。
     *
     * @return 默认名称
     */
    public String getDefaultAgentName() {
        return defaultAgentName;
    }

    /**
     * 候选名称列表（默认名 + 历史别名）。
     *
     * @return 候选名称
     */
    public List<String> getCandidateAgentNames() {
        return candidateAgentNames;
    }

    /**
     * 组装候选名称数组：默认名放首位，别名依次追加。
     *
     * @param defaultAgentName 默认名称
     * @param aliasAgentNames  历史别名
     * @return 候选名称数组
     */
    private static String[] buildCandidateNames(String defaultAgentName, String... aliasAgentNames) {
        String[] names = new String[aliasAgentNames.length + 1];
        names[0] = defaultAgentName;
        System.arraycopy(aliasAgentNames, 0, names, 1, aliasAgentNames.length);
        return names;
    }
}
