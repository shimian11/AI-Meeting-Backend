package com.banma.interview.agent.application.cache;

import com.banma.interview.agent.api.io.resp.AgentPropertiesRespDTO;
import com.banma.interview.agent.dao.entity.AgentPropertiesDO;
import com.banma.interview.agent.service.AgentPropertiesService;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 智能体配置本地缓存：启动时预热全量配置，按 id / 名称两种方式命中。
 *
 * <p>为什么还要回源：缓存只装启动那一刻的全量数据，之后新建的配置不在里面，
 * 命中不到时按 id 或名称回查数据库并补进缓存（写扩散的简化版）。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AgentPropertiesCache implements CommandLineRunner {

    /** 智能体注册表服务（回源用） */
    private final AgentPropertiesService agentPropertiesService;

    /** id → 配置 的内存快照 */
    @Getter
    private final Map<Long, AgentPropertiesDO> agentPropertiesMap = new ConcurrentHashMap<>();

    /**
     * 应用启动完成后预热缓存。
     *
     * @param args 启动参数（未使用）
     */
    @Override
    public void run(String... args) {
        refreshActiveAgents();
    }

    /**
     * 重新加载全量有效配置。
     */
    public void refreshActiveAgents() {
        List<AgentPropertiesDO> agents = agentPropertiesService.listActiveAgents();
        agentPropertiesMap.clear();
        if (agents != null) {
            for (AgentPropertiesDO agent : agents) {
                agentPropertiesMap.put(agent.getId(), agent);
            }
        }
        log.info("智能体配置缓存已预热, size={}", agentPropertiesMap.size());
    }

    /**
     * 按 id 取配置：缓存优先，未命中回源并补缓存。
     *
     * @param agentId 配置 id
     * @return 配置实体；不存在返回 null
     */
    public AgentPropertiesDO getByAgentId(Long agentId) {
        // （1）空 id 直接返回
        if (agentId == null) {
            return null;
        }
        // （2）缓存命中直接返回
        AgentPropertiesDO cached = agentPropertiesMap.get(agentId);
        if (cached != null) {
            return cached;
        }
        // （3）未命中回源数据库，命中后补进缓存
        AgentPropertiesDO latest = agentPropertiesService.getById(agentId);
        if (latest != null) {
            agentPropertiesMap.put(agentId, latest);
            log.info("智能体配置回源命中, id={}, agentName={}", agentId, latest.getAgentName());
            return latest;
        }
        log.warn("智能体配置不存在, id={}", agentId);
        return null;
    }

    /**
     * 按名称取配置：先扫内存，未命中回源。
     *
     * @param agentName 智能体名称
     * @return 配置实体；不存在返回 null
     */
    public AgentPropertiesDO getByAgentName(String agentName) {
        // （1）空名称直接返回
        if (agentName == null || agentName.isBlank()) {
            return null;
        }
        // （2）扫内存
        for (AgentPropertiesDO cached : agentPropertiesMap.values()) {
            if (cached != null && agentName.equals(cached.getAgentName())) {
                return cached;
            }
        }
        // （3）未命中回源：按名称查到 id 后再走 id 缓存
        AgentPropertiesRespDTO latest = agentPropertiesService.getByName(agentName);
        if (latest == null || latest.getId() == null) {
            log.warn("按名称未找到智能体配置, agentName={}", agentName);
            return null;
        }
        return getByAgentId(latest.getId());
    }
}
