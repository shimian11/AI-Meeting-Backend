package com.banma.interview.user.api.io.req;

import lombok.Data;

/**
 * 更新岗位进度请求
 */
@Data
public class JobTargetStatusUpdateReqDTO {

    /**
     * 进度：意向 / 已投递 / 面试中 / 已拿offer / 已挂
     */
    private String status;
}
