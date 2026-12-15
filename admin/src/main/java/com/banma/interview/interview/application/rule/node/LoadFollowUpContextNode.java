package com.banma.interview.interview.application.rule.node;

import com.banma.interview.interview.application.rule.InterviewFollowUpRuleContext;
import com.banma.interview.interview.config.InterviewRuleEngineConfiguration;
import com.yomahub.liteflow.annotation.LiteflowComponent;
import com.yomahub.liteflow.core.NodeComponent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * LiteFlow 节点：进入判定前校验追问上限，缺失或非法时按配置兜底。
 */
@Slf4j
@LiteflowComponent("loadFollowUpContext")
@RequiredArgsConstructor
public class LoadFollowUpContextNode extends NodeComponent {

    /** 规则引擎配置：兜底用的追问上限来源 */
    private final InterviewRuleEngineConfiguration ruleEngineConfiguration;

    /**
     * 校验并修正生效上限；发生修正时告警，便于发现「绕过规则服务执行链」的入口。
     */
    @Override
    public void process() {
        // （1）获取当前会话的规则上下文
        InterviewFollowUpRuleContext context = getContextBean(InterviewFollowUpRuleContext.class);
        // （2）校验上限，非法时按配置兜底并留痕
        int corrected = resolveMaxFollowUp(
                context.getResolvedMaxFollowUp(),
                ruleEngineConfiguration.resolveDefaultMaxFollowUp());
        if (corrected != context.getResolvedMaxFollowUp()) {
            log.warn("追问上限未经规则服务解析，按配置兜底, sessionId={}, questionNumber={}, resolved={}, configured={}",
                    context.getSessionId(),
                    context.getQuestionNumber(),
                    context.getResolvedMaxFollowUp(),
                    corrected);
            context.setResolvedMaxFollowUp(corrected);
        }
    }

    /**
     * 校验并修正生效上限：已解析值优先，缺失或非法时退回配置值（至少 1）。
     *
     * @param resolvedMaxFollowUp   已解析的生效上限（正常由 hydrate 按配置写入）
     * @param configuredMaxFollowUp 配置里的默认上限
     * @return 可用的正数上限
     */
    static int resolveMaxFollowUp(int resolvedMaxFollowUp, int configuredMaxFollowUp) {
        if (resolvedMaxFollowUp > 0) {
            return resolvedMaxFollowUp;
        }
        return Math.max(configuredMaxFollowUp, 1);
    }
}
