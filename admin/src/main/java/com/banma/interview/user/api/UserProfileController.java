package com.banma.interview.user.api;

import com.banma.interview.agent.service.AgentFileAssetService;
import com.banma.interview.common.convention.annotation.CurrentUser;
import com.banma.interview.common.convention.result.Result;
import com.banma.interview.common.convention.result.Results;
import com.banma.interview.interview.api.io.resp.ResumeListRespDTO;
import com.banma.interview.user.api.io.req.DirectionUpdateReqDTO;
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
     * 查询档案（面试方向）。
     */
    @GetMapping("/profile")
    public Result<UserProfileRespDTO> getProfile(@CurrentUser String username) {
        return Results.success(userProfileService.getProfile(username));
    }

    /**
     * 更新面试方向（四方向白名单校验）。
     */
    @PutMapping("/profile/direction")
    public Result<Void> updateDirection(@RequestBody DirectionUpdateReqDTO req,
                                        @CurrentUser String username) {
        userProfileService.updateDirection(req.getDirection(), username);
        return Results.success();
    }

}
