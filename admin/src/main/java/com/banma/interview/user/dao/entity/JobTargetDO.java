package com.banma.interview.user.dao.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

/**
 * 用户目标岗位
 */
@Data
@TableName("t_job_target")
public class JobTargetDO {

    /**
     * 主键ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 用户ID（t_user.id）
     */
    private Long userId;

    /**
     * 目标公司
     */
    private String company;

    /**
     * 目标岗位
     */
    private String role;

    /**
     * 城市
     */
    private String city;

    /**
     * 进度：意向 / 已投递 / 面试中 / 已拿offer / 已挂
     */
    private String status;

    /**
     * 创建时间（插入时自动填充）
     */
    @TableField(fill = FieldFill.INSERT)
    private Date createTime;

    /**
     * 修改时间（插入与更新时自动填充）
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;
}
