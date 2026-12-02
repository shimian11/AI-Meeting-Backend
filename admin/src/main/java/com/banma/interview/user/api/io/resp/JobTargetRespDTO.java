package com.banma.interview.user.api.io.resp;

import lombok.Data;

import java.util.Date;

/**
 * 目标岗位响应
 */
@Data
public class JobTargetRespDTO {

    /**
     * id，由 JacksonConfig 全局序列化为字符串（防 JS 精度丢失）
     */
    private Long id;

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
     * 创建时间（Date 序列化为毫秒时间戳）
     */
    private Date createTime;
}
