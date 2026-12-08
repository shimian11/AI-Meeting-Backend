package com.banma.interview.interview.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 面试跟进规则引擎配置。
 */
@Data
@Component
@ConfigurationProperties(prefix = "banma-interview.interview.rule-engine")
public class InterviewRuleEngineConfiguration {

    /**
     * 追问上限的内置默认值。(yaml 未配置或配置非法时才会用到)
     */
    public static final int DEFAULT_MAX_FOLLOW_UP = 2;

    private Boolean enable = true;

    private String defaultChainId = "default_followup_chain";

    private Boolean failOpen = true;

    private String ruleVersion = "v1.0.0";

    private Integer defaultMaxFollowUp = DEFAULT_MAX_FOLLOW_UP;

    private Integer defaultLowScoreThreshold = 60;

    /**
     * 取「生效的追问上限」：yaml 配置合法就用配置值，否则用内置默认值。
     */
    public int resolveDefaultMaxFollowUp() {
        return defaultMaxFollowUp != null && defaultMaxFollowUp > 0
                ? defaultMaxFollowUp
                : DEFAULT_MAX_FOLLOW_UP;
    }
}
