package com.banma.interview.agent.application;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 场景与智能体名称的绑定配置
 */
@Data
@Component
@ConfigurationProperties(prefix = "banma-interview.agent-binding")
public class BusinessAgentBindingProperties {

    /** 通用对话智能体名称 */
    private String generalAgentChat;

    /** 评分官名称（同时产出 follow_up） */
    private String interviewAnswerEvaluation;

    /** 神态官名称 */
    private String interviewDemeanor;

    /** 面试提问官名称（建会话时绑定的面试官身份） */
    private String interviewQuestionAsking;

    /**
     * 按场景取配置中的智能体名称。
     *
     * @param scene 业务场景
     * @return 配置名称；scene 为空时返回 null
     */
    public String resolveAgentName(BusinessAgentScene scene) {
        if (scene == null) {
            return null;
        }
        return switch (scene) {
            case GENERAL_AGENT_CHAT -> generalAgentChat;
            case INTERVIEW_ANSWER_EVALUATION -> interviewAnswerEvaluation;
            case INTERVIEW_DEMEANOR -> interviewDemeanor;
            case INTERVIEW_QUESTION_ASKING -> interviewQuestionAsking;
        };
    }
}
