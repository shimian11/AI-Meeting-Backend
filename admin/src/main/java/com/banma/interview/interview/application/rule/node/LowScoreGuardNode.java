package com.banma.interview.interview.application.rule.node;

import com.banma.interview.interview.application.rule.InterviewFollowUpRuleContext;
import com.yomahub.liteflow.annotation.LiteflowComponent;
import com.yomahub.liteflow.core.NodeComponent;

/**
 * LiteFlow 节点：回答得分过低（答得很差）时禁止继续追问。
 *
 * <p>评分基准里 40 分以下属于「结论错误或答非所问」，继续追问没有意义；
 * 追问只针对「方向正确但有遗漏/表述含糊」的回答。</p>
 */
@LiteflowComponent("lowScoreGuard")
public class LowScoreGuardNode extends NodeComponent {

    /**
     * 得分低于低分阈值时标记无需追问，并终止后续判定。
     */
    @Override
    public void process() {
        // （1）获取当前会话的规则上下文
        InterviewFollowUpRuleContext context = getContextBean(InterviewFollowUpRuleContext.class);
        // （2）已被更早的守卫否决（如已完成/到上限）时保持原原因，不覆盖
        if (context.isTerminated()) {
            return;
        }
        // （3）得分低于阈值视为答得太差，硬否决追问
        Integer score = context.getScore();
        if (score != null && score < context.getLowScoreThreshold()) {
            context.markNoFollowUp(
                    "ANSWER_TOO_POOR",
                    "answer too poor to follow up: " + score + " < " + context.getLowScoreThreshold()
            );
        }
    }
}
