package com.banma.interview.common.config.user;

import com.banma.interview.common.ratelimit.RequestRateLimitPolicy;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 请求限流配置。
 */
@Data
@Component
@ConfigurationProperties(prefix = "banma-interview.flow-limit")
public class UserFlowRiskControlConfiguration {

    /**
     * 是否启用请求限流。
     */
    private Boolean enable = true;

    /**
     * 首选时间窗口大小（秒）。
     */
    private Long timeWindowSeconds = 1L;

    /**
     * 为兼容已有本地配置而保留的旧属性。
     */
    private Long timeWindow;

    /**
     * 配置窗口内允许的最大许可数。
     */
    private Long maxAccessCount = 20L;

    /**
     * 单次请求消耗的许可数。
     */
    private Long requestedTokens = 1L;

    /**
     * 答题接口（高频、中等开销）限流桶。
     */
    private Long interviewAnswerMaxAccessCount = 8L;

    private Long interviewAnswerTimeWindowSeconds = 1L;

    /**
     * 重负载接口（简历解析、形象评估）限流桶。
     */
    private Long interviewHeavyMaxAccessCount = 2L;

    private Long interviewHeavyTimeWindowSeconds = 1L;

    /**
     * 其他面试接口（查询/恢复/报告）限流桶。
     */
    private Long interviewReadMaxAccessCount = 15L;

    private Long interviewReadTimeWindowSeconds = 1L;

    /**
     * 触发外部工作流的面试接口专用 AI 调用限流桶。
     */
    private Long interviewAiCallMaxAccessCount = 6L;

    private Long interviewAiCallTimeWindowSeconds = 1L;

    /**
     * 各限流器共用的 Redis key 前缀。
     */
    private String keyPrefix = "banma-interview:rate-limit";

    /**
     * 应跳过请求限流的路径。
     */
    private List<String> skipPathPrefixes = new ArrayList<>(List.of("/actuator", "/error"));

    public Long getTimeWindowSeconds() {
        return timeWindowSeconds != null ? timeWindowSeconds : (timeWindow != null ? timeWindow : 1L);
    }

    public RequestRateLimitPolicy resolvePolicy(String requestUri) {
        String uri = requestUri == null ? "" : requestUri;
        if (isAnswerEndpoint(uri)) {
            return buildPolicy("interview-answer", interviewAnswerMaxAccessCount, interviewAnswerTimeWindowSeconds);
        }
        if (isHeavyEndpoint(uri)) {
            return buildPolicy("interview-heavy", interviewHeavyMaxAccessCount, interviewHeavyTimeWindowSeconds);
        }
        if (uri.startsWith("/api/banma/v1/interview")) {
            return buildPolicy("interview-read", interviewReadMaxAccessCount, interviewReadTimeWindowSeconds);
        }
        return buildPolicy("default", maxAccessCount, getTimeWindowSeconds());
    }

    public RequestRateLimitPolicy resolveAiPolicy(String requestUri) {
        String uri = requestUri == null ? "" : requestUri;
        if (!isAiEndpoint(uri)) {
            return null;
        }
        return buildPolicy("interview-ai", interviewAiCallMaxAccessCount, interviewAiCallTimeWindowSeconds);
    }

    private boolean isAnswerEndpoint(String uri) {
        return uri.contains("/interview/answer");
    }

    private boolean isHeavyEndpoint(String uri) {
        return uri.endsWith("/interview-questions") || uri.endsWith("/demeanor-evaluation");
    }

    private boolean isAiEndpoint(String uri) {
        return isAnswerEndpoint(uri) || isHeavyEndpoint(uri);
    }

    private RequestRateLimitPolicy buildPolicy(String bucketName, Long maxAccess, Long windowSeconds) {
        return new RequestRateLimitPolicy(
                bucketName,
                positiveOrDefault(maxAccess, positiveOrDefault(maxAccessCount, 20L)),
                positiveOrDefault(windowSeconds, positiveOrDefault(getTimeWindowSeconds(), 1L)),
                positiveOrDefault(requestedTokens, 1L)
        );
    }

    private long positiveOrDefault(Long value, long defaultValue) {
        return value != null && value > 0 ? value : defaultValue;
    }
}
