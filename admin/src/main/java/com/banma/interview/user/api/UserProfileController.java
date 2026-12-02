package com.banma.interview.user.api;

import com.banma.interview.agent.service.AgentFileAssetService;
import com.banma.interview.common.convention.annotation.CurrentUser;
import com.banma.interview.common.convention.result.Result;
import com.banma.interview.common.convention.result.Results;
import com.banma.interview.interview.api.io.resp.ResumeListRespDTO;
import com.banma.interview.user.api.io.req.DirectionUpdateReqDTO;
import com.banma.interview.user.api.io.req.JobTargetCreateReqDTO;
import com.banma.interview.user.api.io.req.JobTargetStatusUpdateReqDTO;
import com.banma.interview.user.api.io.resp.JobTargetRespDTO;
import com.banma.interview.user.api.io.resp.UserProfileRespDTO;
import com.banma.interview.user.service.UserProfileService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 用户档案：简历管理 + 面试方向
 */
@RestController
@RequestMapping("/api/banma/v1/users")
@RequiredArgsConstructor
public class UserProfileController {

    private final AgentFileAssetService  agentFileAssetService;
    private final UserProfileService userProfileService;

    /**
     * 简历列表（含默认标记与预览地址）。
     */
    @GetMapping("/resumes")
    public Result<List<ResumeListRespDTO>> listResumes(@CurrentUser String username) {
        return Results.success(agentFileAssetService.listResumes(username));
    }

    /**
     * 设为默认简历。
     */
    @PutMapping("/resumes/{id}/default")
    public Result<Void> setDefaultResume(@PathVariable Long id, @CurrentUser String username) {
        agentFileAssetService.setDefaultResume(id, username);
        return Results.success();
    }

    /**
     * 删除简历（逻辑删除；删默认时自动顺延）。
     */
    @DeleteMapping("/resumes/{id}")
    public Result<Void> deleteResume(@PathVariable Long id, @CurrentUser String username) {
        agentFileAssetService.deleteResume(id, username);
        return Results.success();
    }

    /**
     * 查询档案（面试方向 + 目标岗位）。
     */
    @GetMapping("/profile")
    public Result<UserProfileRespDTO> getProfile(@CurrentUser Long userId) {
        return Results.success(userProfileService.getProfile(userId));
    }

    /**
     * 更新面试方向（四方向白名单校验）。
     */
    @PutMapping("/profile/direction")
    public Result<Void> updateDirection(@RequestBody DirectionUpdateReqDTO req,
                                        @CurrentUser Long userId) {
        userProfileService.updateDirection(req.getDirection(), userId);
        return Results.success();
    }

    /**
     * 新增目标岗位（公司与岗位必填，进度五态白名单）。
     */
    @PostMapping("/profile/jobs")
    public Result<JobTargetRespDTO> createJob(@RequestBody JobTargetCreateReqDTO req,
                                              @CurrentUser Long userId) {
        return Results.success(userProfileService.createJob(req, userId));
    }

    /**
     * 删除目标岗位（物理删，按 id + 当前用户校验归属）。
     */
    @DeleteMapping("/profile/jobs/{id}")
    public Result<Void> deleteJob(@PathVariable Long id, @CurrentUser Long userId) {
        userProfileService.deleteJob(id, userId);
        return Results.success();
    }

    /**
     * 更新岗位进度（五态白名单，按 id + 当前用户校验归属）。
     */
    @PutMapping("/profile/jobs/{id}/status")
    public Result<Void> updateJobStatus(@PathVariable Long id,
                                        @RequestBody JobTargetStatusUpdateReqDTO req,
                                        @CurrentUser Long userId) {
        userProfileService.updateJobStatus(id, req.getStatus(), userId);
        return Results.success();
    }

}
