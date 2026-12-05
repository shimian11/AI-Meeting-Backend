package com.banma.interview.agent.api.io.req;

import lombok.Data;

/**
 * 智能体注册表请求：id 为空表示新增，非空表示编辑；分页查询复用本对象。
 */
@Data
public class AgentPropertiesReqDTO {

    /** Agent 唯一标识 ID，为空表示新增，非空表示编辑 */
    private Long id;

    /** Agent 名称（与场景绑定配置逐字一致） */
    private String agentName;

    /** 当前页码（分页查询用） */
    private Integer pageNum;

    /** 每页数量（分页查询用） */
    private Integer pageSize;
}
