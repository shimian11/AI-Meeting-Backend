package com.banma.interview.agent.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.banma.interview.agent.api.io.req.AgentPropertiesReqDTO;
import com.banma.interview.agent.api.io.resp.AgentPropertiesRespDTO;
import com.banma.interview.agent.dao.entity.AgentPropertiesDO;
import com.banma.interview.agent.dao.mapper.AgentPropertiesMapper;
import com.banma.interview.agent.service.AgentPropertiesService;
import com.banma.interview.common.convention.result.PageInfo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 智能体注册表服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AgentPropertiesServiceImpl extends ServiceImpl<AgentPropertiesMapper, AgentPropertiesDO>
        implements AgentPropertiesService {

    /**
     * 新增智能体配置。
     *
     * @param requestParam 名称请求体
     */
    @Override
    @Transactional
    public void create(AgentPropertiesReqDTO requestParam) {
        // （1）复制请求属性并补全时间后入库
        AgentPropertiesDO agentPropertiesDO = new AgentPropertiesDO();
        BeanUtils.copyProperties(requestParam, agentPropertiesDO);
        agentPropertiesDO.setCreateTime(new Date());
        agentPropertiesDO.setUpdateTime(new Date());
        save(agentPropertiesDO);
        log.info("智能体配置已创建, id={}, agentName={}", agentPropertiesDO.getId(), agentPropertiesDO.getAgentName());
    }

    /**
     * 物理删除智能体配置。
     *
     * @param id 配置 id
     */
    @Override
    @Transactional
    public void delete(Long id) {
        // （1）注册表无历史价值，直接删行
        boolean removed = removeById(id);
        log.info("智能体配置删除完成, id={}, removed={}", id, removed);
    }

    /**
     * 更新智能体配置。
     *
     * @param requestParam 名称请求体（id 必填）
     */
    @Override
    @Transactional
    public void update(AgentPropertiesReqDTO requestParam) {
        // （1）按 id 更新名称并刷新更新时间
        LambdaUpdateWrapper<AgentPropertiesDO> updateWrapper = Wrappers.lambdaUpdate(AgentPropertiesDO.class)
                .eq(AgentPropertiesDO::getId, requestParam.getId())
                .set(AgentPropertiesDO::getAgentName, requestParam.getAgentName())
                .set(AgentPropertiesDO::getUpdateTime, new Date());
        update(updateWrapper);
        log.info("智能体配置已更新, id={}, agentName={}", requestParam.getId(), requestParam.getAgentName());
    }

    /**
     * 按名称查询智能体配置（查不到时返回空对象，id 为 null）。
     *
     * @param name 智能体名称
     * @return 配置响应体
     */
    @Override
    public AgentPropertiesRespDTO getByName(String name) {
        // （1）按名称查一条
        AgentPropertiesDO agentPropertiesDO = baseMapper.selectOne(Wrappers.lambdaQuery(AgentPropertiesDO.class)
                .eq(AgentPropertiesDO::getAgentName, name));
        // （2）存在时复制属性
        AgentPropertiesRespDTO result = new AgentPropertiesRespDTO();
        if (agentPropertiesDO != null) {
            BeanUtils.copyProperties(agentPropertiesDO, result);
        } else {
            log.warn("按名称未查不到智能体配置, agentName={}", name);
        }
        return result;
    }

    /**
     * 分页查询智能体配置。
     *
     * @param requestParam 分页参数
     * @return 分页结果
     */
    @Override
    public PageInfo<AgentPropertiesRespDTO> getByPage(AgentPropertiesReqDTO requestParam) {
        // （1）分页查询（按创建时间倒序）
        Page<AgentPropertiesDO> page = new Page<>(requestParam.getPageNum(), requestParam.getPageSize());
        Page<AgentPropertiesDO> agentPropertiesDOPage = baseMapper.selectPage(page,
                Wrappers.lambdaQuery(AgentPropertiesDO.class).orderByDesc(AgentPropertiesDO::getCreateTime));
        // （2）逐条转换
        List<AgentPropertiesRespDTO> resultList = agentPropertiesDOPage.getRecords().stream()
                .map(item -> {
                    AgentPropertiesRespDTO respDTO = new AgentPropertiesRespDTO();
                    BeanUtils.copyProperties(item, respDTO);
                    return respDTO;
                })
                .collect(Collectors.toList());
        // （3）组装分页信息
        PageInfo<AgentPropertiesRespDTO> pageInfo = new PageInfo<>();
        pageInfo.setRecords(resultList);
        pageInfo.setTotal(agentPropertiesDOPage.getTotal());
        pageInfo.setCurrent(agentPropertiesDOPage.getCurrent());
        pageInfo.setPages(agentPropertiesDOPage.getPages());
        pageInfo.setSize(agentPropertiesDOPage.getSize());
        return pageInfo;
    }

    /**
     * 查询最新创建的 10 个智能体配置。
     *
     * @return 配置列表
     */
    @Override
    public List<AgentPropertiesDO> listTop10() {
        return baseMapper.selectList(Wrappers.lambdaQuery(AgentPropertiesDO.class)
                .orderByDesc(AgentPropertiesDO::getCreateTime)
                .last("limit 10"));
    }

    /**
     * 查询所有智能体配置，按创建时间倒序（启动时预热缓存用）。
     *
     * @return 配置列表
     */
    @Override
    public List<AgentPropertiesDO> listActiveAgents() {
        return baseMapper.selectList(Wrappers.lambdaQuery(AgentPropertiesDO.class)
                .orderByDesc(AgentPropertiesDO::getCreateTime));
    }
}
