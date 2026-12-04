package com.banma.interview.agent.dao.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

/**
 * 简历文件元数据（表 {@code agent_file_asset}）。
 *
 * <p>文件本体在 MinIO，本表只存「谁传的、叫什么、多大、对象键是哪把」；
 * 删除语义为物理删除：先删 MinIO 对象再删本行，旧预签名链接立即失效。</p>
 */
@Data
@TableName("agent_file_asset")
public class AgentFileAssetDO {

    /**
     * 主键ID（MySQL 自增）
     */
    private Long id;

    /**
     * 上传用户名（值=邮箱），简历归属与归属校验的唯一依据
     */
    private String userName;

    /**
     * 业务类型：resume/kb/audio，简历列表按 resume 过滤
     */
    private String bizType;

    /**
     * 原始文件名（展示用）
     */
    private String fileName;

    /**
     * 文件大小（字节）
     */
    private Long fileSize;

    /**
     * MinIO 对象键：现签预签名 URL 与删除对象的唯一依据
     */
    private String minioKey;

    /**
     * 是否默认简历：0 否 1 是（同一用户最多一份为 1，业务层保证）
     */
    private Integer isDefault;

    /**
     * 创建时间
     */
    private Date createTime;

    /**
     * 修改时间（列表按它倒序）
     */
    private Date updateTime;
}
