package com.banma.interview.user.api.io.resp;

import lombok.Data;

import java.util.List;

/**
 * 用户档案响应：面试方向 + 目标岗位
 */
@Data
public class UserProfileRespDTO {

    /**
     * 面试方向
     */
    private String direction;

    /**
     * 目标岗位列表（按创建时间倒序）
     */
    private List<JobTargetRespDTO> jobs;
}
