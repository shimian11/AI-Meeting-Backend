package com.banma.interview.interview.application.rule;

import lombok.Data;

import java.util.List;

/**
 * LiteFlow 节点使用的后续规则上下文。
 */
@Data
public class InterviewFollowUpRuleContext {

    /** 会话ID */
    private String sessionId;

    /** 当前题号（如 "3"，追问为 "3-F1"） */
    private String questionNumber;

    /** 当前追问次数 */
    private int followUpCount;

    /** 生效的最大追问次数（由规则服务按配置解析后写入，判定只看它） */
    private int resolvedMaxFollowUp;

    /** 当前答题得分 */
    private Integer score;

    /** 低分阈值：得分低于此分视为答得太差，直接不追问（硬否决） */
    private int lowScoreThreshold;

    /** AI评估结果中是否建议追问 */
    private boolean followUpNeededFromAi;

    /** AI评估出的缺失知识点列表 */
    private List<String> missingPoints;

    /** AI建议的追问问题提示 */
    private String followUpQuestionHint;

    /** 面试是否已完成 */
    private boolean interviewCompleted;

    /** 当前执行的规则链ID */
    private String chainId;

    /** 规则引擎版本号 */
    private String ruleVersion;

    /** 是否已终止（守卫节点已拦截，跳过后续所有节点） */
    private boolean terminated;

    private InterviewFollowUpRuleDecision decision;

    /**
     * 标记无需追问（硬否决）。
     *
     * <p>只有守卫节点用它：完成态、追问次数到顶、答得太差（低分）。它会终止整条链，
     * 且直接覆盖原因，因为「不能追问」比「为什么想追问」更重要。</p>
     */
    public void markNoFollowUp(String reasonCode, String reasonText) {
        ensureDecision();
        decision.setNeedFollowUp(false);
        decision.setReasonCode(reasonCode);
        decision.setReasonText(reasonText);
        terminated = true;
    }

    /**
     * 标记需要追问。
     *
     * <p>原因码/原因按链执行顺序「叠加」，不能「首个命中即锁定</p>
     */
    public void markNeedFollowUp(String reasonCode, String reasonText) {
        ensureDecision();
        decision.setNeedFollowUp(true);
        decision.setReasonCode(appendReason(decision.getReasonCode(), reasonCode, "+"));
        decision.setReasonText(appendReason(decision.getReasonText(), reasonText, "; "));
    }

    /**
     * 固化最终决策：补默认原因、追问上限、链路与版本信息。
     *
     * <p>{@code resolvedMaxFollowUp} 的唯一计算点是
     * {@code InterviewFollowUpRuleService#hydrateContext}（取自 yaml 配置）；
     * 这里只做兜底，保证绕过规则服务直接跑链时也不会是 0。</p>
     */
    public void finalizeDecision(boolean fallback) {
        ensureDecision();
        if (decision.getReasonCode() == null || decision.getReasonCode().isBlank()) {
            decision.setReasonCode("NO_RULE_TRIGGER");
            decision.setReasonText("no follow-up trigger matched");
            decision.setNeedFollowUp(false);
        }
        decision.setResolvedMaxFollowUp(resolvedMaxFollowUp > 0 ? resolvedMaxFollowUp : 1);
        decision.setChainId(chainId);
        decision.setRuleVersion(ruleVersion);
        decision.setFallback(fallback);
    }

    /**
     * 确保决策对象存在，若不存在则创建。
     */
    private void ensureDecision() {
        if (decision == null) {
            decision = new InterviewFollowUpRuleDecision();
        }
    }

    /**
     * 把新原因拼到已有原因之后。
     *
     * @param existing  已有原因（可为空）
     * @param token     本次命中的原因
     * @param separator 拼接符（原因码用 "+"，原因文本用 "; "）
     * @return 合并后的原因；重复的 token 不会重复追加
     */
    private String appendReason(String existing, String token, String separator) {
        if (token == null || token.isBlank()) {
            return existing;
        }
        if (existing == null || existing.isBlank()) {
            return token;
        }
        if (existing.equals(token) || existing.contains(token)) {
            return existing;
        }
        return existing + separator + token;
    }
}