package com.banma.interview.user.service;

import com.banma.interview.user.api.io.resp.UserProfileRespDTO;

/**
 * 用户档案服务：面试方向等档案级配置
 */
public interface UserProfileService {

    /**
     * 查询当前用户档案
     *
     * @param username 登录用户名（值=邮箱）
     * @return 档案信息
     */
    UserProfileRespDTO getProfile(String username);

    /**
     * 更新面试方向（四方向白名单校验）
     *
     * @param direction 方向取值
     * @param username  登录用户名
     */
    void updateDirection(String direction, String username);
}
