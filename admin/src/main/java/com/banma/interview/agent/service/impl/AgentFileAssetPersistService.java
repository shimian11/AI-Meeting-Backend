package com.banma.interview.agent.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.banma.interview.agent.dao.entity.AgentFileAssetDO;
import com.banma.interview.agent.dao.mapper.AgentFileAssetMapper;
import com.banma.interview.common.convention.exception.ClientException;
import com.banma.interview.common.enums.FileErrorCodeEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;

/**
 * 文件资产的短事务落库服务。
 *
 * <p>为什么单独建类：{@code @Transactional} 靠 Spring 代理生效，同一个类里
 * {@code this.xxx()} 不经过代理 → 事务不生效（自调用陷阱）。MinIO 上传属于外部 I/O，
 * 必须留在事务外，只让 SQL 进出事务。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AgentFileAssetPersistService {

    /** 简历业务类型：同一用户首份自动设为默认 */
    private static final String BIZ_TYPE_RESUME = "resume";

    /** 文件资产 Mapper（本类只做落库，不承载业务编排） */
    private final AgentFileAssetMapper agentFileAssetMapper;

    /**
     * 落库文件资产：同一用户第一份简历自动置为默认。
     *
     * @param asset 除 isDefault 外字段已填好的实体
     */
    @Transactional(rollbackFor = Exception.class)
    public void persist(AgentFileAssetDO asset) {
        // （1）统计该用户已有简历数：0 表示首份
        Long existing = agentFileAssetMapper.selectCount(Wrappers.<AgentFileAssetDO>lambdaQuery()
                .eq(AgentFileAssetDO::getUserName, asset.getUserName())
                .eq(AgentFileAssetDO::getBizType, BIZ_TYPE_RESUME));
        asset.setIsDefault(existing == 0 ? 1 : 0);

        // （2）插入；失败抛业务异常，由调用方补偿删除已上传的对象
        if (agentFileAssetMapper.insert(asset) != 1) {
            log.error("文件资产落库失败, username={}, key={}", asset.getUserName(), asset.getMinioKey());
            throw new ClientException("保存文件资产记录失败", FileErrorCodeEnum.FILE_RECORD_SAVE_FAILED);
        }
        log.info("文件资产已落库, id={}, username={}, isDefault={}, key={}",
                asset.getId(), asset.getUserName(), asset.getIsDefault(), asset.getMinioKey());
    }

    /**
     * 物理删除记录，并在删的是默认简历时顺延最新一份为默认。
     *
     * @param id       简历 id
     * @param username 归属用户
     */
    @Transactional(rollbackFor = Exception.class)
    public void removeAndPromoteDefault(Long id, String username) {
        // （1）二次读取：并发下可能已被删掉，视为成功
        AgentFileAssetDO target = agentFileAssetMapper.selectById(id);
        if (target == null) {
            log.warn("删除时记录已不存在，按成功处理, id={}, username={}", id, username);
            return;
        }
        boolean wasDefault = Integer.valueOf(1).equals(target.getIsDefault());

        // （2）物理删除
        agentFileAssetMapper.deleteById(id);
        log.info("简历记录已物理删除, id={}, username={}, wasDefault={}", id, username, wasDefault);

        // （3）删的是默认 → 顺延最新一份
        if (wasDefault) {
            AgentFileAssetDO next = agentFileAssetMapper.selectOne(Wrappers.<AgentFileAssetDO>lambdaQuery()
                    .eq(AgentFileAssetDO::getUserName, username)
                    .eq(AgentFileAssetDO::getBizType, BIZ_TYPE_RESUME)
                    .orderByDesc(AgentFileAssetDO::getUpdateTime)
                    .last("limit 1"));
            if (next != null) {
                next.setIsDefault(1);
                next.setUpdateTime(new Date());
                agentFileAssetMapper.updateById(next);
                log.info("默认简历已顺延, newDefaultId={}, username={}", next.getId(), username);
            } else {
                log.info("已无剩余简历可顺延默认, username={}", username);
            }
        }
    }
}
