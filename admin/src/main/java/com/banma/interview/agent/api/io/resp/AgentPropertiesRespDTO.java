package com.banma.interview.agent.api.io.resp;

import lombok.Data;

/**
 * 智能体注册表响应
 */
@Data
public class AgentPropertiesRespDTO {

    /** Agent 唯一标识 ID */
    private Long id;

    /** Agent 名称（与场景绑定配置逐字一致） */
    private String agentName;
}
