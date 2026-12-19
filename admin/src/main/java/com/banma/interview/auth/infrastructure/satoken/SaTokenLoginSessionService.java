package com.banma.interview.auth.infrastructure.satoken;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.util.StrUtil;
import com.banma.interview.auth.application.LoginSessionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class SaTokenLoginSessionService implements LoginSessionService {

    @Override
    public void login(String username) {
        StpUtil.login(username);
    }

    @Override
    public void logoutCurrent() {
        StpUtil.logout();
    }

    @Override
    public boolean isCurrentLoggedIn() {
        try {
            return StpUtil.isLogin();
        } catch (Exception ex) {
            log.error("检查当前登录状态失败: {}", ex.getMessage());
            return false;
        }
    }

    @Override
    public String getCurrentToken() {
        try {
            return StpUtil.getTokenValue();
        } catch (Exception ex) {
            log.error("获取当前 token 失败: {}", ex.getMessage());
            return null;
        }
    }

    @Override
    public String getCurrentLoginId() {
        try {
            Object loginId = StpUtil.getLoginId();
            return loginId != null ? loginId.toString() : null;
        } catch (Exception ex) {
            log.error("获取当前登录 id 失败: {}", ex.getMessage());
            return null;
        }
    }

    @Override
    public void logoutByToken(String token) {
        if (StrUtil.isBlank(token)) {
            return;
        }
        try {
            StpUtil.logoutByTokenValue(token);
        } catch (Exception ex) {
            log.error("按 token 退出登录失败: {}", ex.getMessage());
        }
    }

    @Override
    public long getTokenTimeout(String token) {
        if (StrUtil.isBlank(token)) {
            return -2L;
        }
        try {
            return StpUtil.getTokenTimeout(token);
        } catch (Exception ex) {
            log.error("获取 token 超时时间失败: {}", ex.getMessage());
            return -2L;
        }
    }
}
