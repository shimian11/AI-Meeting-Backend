package com.banma.interview.interview.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 面试答题并发与幂等的防护配置
 */
@Data
@Component
@ConfigurationProperties(prefix = "banma-interview.interview.answer-guard")
public class InterviewAnswerGuardConfiguration {

    /**
     * 会话 + 题目锁的持有时长（秒）
     * <=0 表示使用 Redisson 看门狗模式
     */
    private Long lockExpireSeconds = 120L;

    /**
     * 当 lockExpireSeconds <= 0 时启用 Redisson 看门狗模式
     */
    private Boolean lockWatchdogEnabled = true;

    /**
     * 处理中标记的 TTL（秒）
     */
    private Long processingExpireSeconds = 120L;

    /**
     * 慢链路的长时间保护 TTL（秒）
     */
    private Long processingLongTailExpireSeconds = 300L;

    /**
     * 重放结果的 TTL（小时）
     */
    private Long replayExpireHours = 24L;

    /**
     * 锁等待时长（毫秒）
     */
    private Long lockWaitMillis = 0L;
}
