package com.banma.interview.interview.application.rule.node;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 链内自校验节点：已解析值优先，只在缺失/非法时用配置兜底。
 */
class LoadFollowUpContextNodeTest {

    @Test
    void shouldKeepResolvedValueWhenRuleServiceAlreadyResolved() {
        assertEquals(3, LoadFollowUpContextNode.resolveMaxFollowUp(3, 2));
    }

    @Test
    void shouldFallbackToConfiguredValueWhenResolvedMissing() {
        assertEquals(2, LoadFollowUpContextNode.resolveMaxFollowUp(0, 2));
        assertEquals(1, LoadFollowUpContextNode.resolveMaxFollowUp(-1, 0));
    }
}
