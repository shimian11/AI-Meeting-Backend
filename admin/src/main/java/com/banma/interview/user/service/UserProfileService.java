package com.banma.interview.user.service;

import com.banma.interview.user.api.io.req.JobTargetCreateReqDTO;
import com.banma.interview.user.api.io.resp.JobTargetRespDTO;
import com.banma.interview.user.api.io.resp.UserProfileRespDTO;

import java.util.List;

/**
 * 用户档案服务：面试方向与目标岗位
 */
public interface UserProfileService {

    /**
     * 查询当前用户档案（方向 + 岗位列表）
     *
     * @param userId 登录用户 id
     * @return 档案信息
     */
    UserProfileRespDTO getProfile(Long userId);

    /**
     * 更新面试方向（四方向白名单校验）
     *
     * @param direction 方向取值
     * @param userId    登录用户 id
     */
    void updateDirection(String direction, Long userId);

    /**
     * 查询目标岗位列表（按创建时间倒序）
     *
     * @param userId 登录用户 id
     * @return 岗位列表
     */
    List<JobTargetRespDTO> listJobs(Long userId);

    /**
     * 新增目标岗位
     *
     * @param req    新增请求
     * @param userId 登录用户 id
     * @return 新建的岗位
     */
    JobTargetRespDTO createJob(JobTargetCreateReqDTO req, Long userId);

    /**
     * 删除目标岗位（物理删，按 id + userId 校验归属）
     *
     * @param id     岗位 id
     * @param userId 登录用户 id
     */
    void deleteJob(Long id, Long userId);

    /**
     * 更新岗位进度（五态白名单校验，按 id + userId 校验归属）
     *
     * @param id     岗位 id
     * @param status 新进度
     * @param userId 登录用户 id
     */
    void updateJobStatus(Long id, String status, Long userId);
}
