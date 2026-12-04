package com.banma.interview.agent.dao.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

/**
 * 智能体注册表（表 {@code agent_properties}）。
 *
 * <p>业务只按 {@code agentName} 查 {@code id}（建会话 / 评分 / 通用对话三个场景），
 * 凭证一律放 {@code .env}，本表不存任何密钥；删除为物理删除。</p>
 */
@Data
@TableName("agent_properties")
public class AgentPropertiesDO {

    /**
     * 主键ID（MySQL 自增，作为外部标识写进 interview_question.agent_id）
     */
    private Long id;

    /**
     * 智能体名称（场景键：与 application.yaml 的 agent-binding 默认值逐字一致）
     */
    private String agentName;

    /**
     * 创建时间
     */
    private Date createTime;

    /**
     * 修改时间
     */
    private Date updateTime;
}
