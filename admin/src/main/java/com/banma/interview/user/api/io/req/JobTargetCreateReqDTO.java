package com.banma.interview.user.api.io.req;

import lombok.Data;

/**
 * 新增目标岗位请求
 */
@Data
public class JobTargetCreateReqDTO {

    /**
     * 目标公司，必填
     */
    private String company;

    /**
     * 目标岗位，必填
     */
    private String role;

    /**
     * 城市，可空
     */
    private String city;

    /**
     * 进度：意向 / 已投递 / 面试中 / 已拿offer / 已挂；空则默认「意向」
     */
    private String status;
}
