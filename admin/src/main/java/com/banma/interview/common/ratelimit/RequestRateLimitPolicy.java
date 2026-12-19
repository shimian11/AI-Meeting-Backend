package com.banma.interview.common.ratelimit;

/**
 * 生效的按桶限流策略。
 */
public record RequestRateLimitPolicy(
        String bucketName,
        long maxAccessCount,
        long timeWindowSeconds,
        long requestedTokens) {
}
