package com.banma.interview.interview.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 面试轮次持久化的重试补偿配置
 */
@Data
@Component
@ConfigurationProperties(prefix = "banma-interview.interview.turn-repair")
public class InterviewTurnRepairConfiguration {

    private Boolean enable = true;

    private Long fixedDelayMillis = 3000L;

    private Integer batchSize = 50;

    private Integer maxRetries = 6;
}
