package com.banma.interview.user.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.banma.interview.common.convention.exception.ClientException;
import com.banma.interview.common.enums.UserErrorCodeEnum;
import com.banma.interview.user.api.io.resp.UserProfileRespDTO;
import com.banma.interview.user.dao.entity.UserDO;
import com.banma.interview.user.dao.mapper.UserMapper;
import com.banma.interview.user.service.UserProfileService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Set;

/**
 * 用户档案服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserProfileServiceImpl extends ServiceImpl<UserMapper, UserDO>
        implements UserProfileService {

    /**
     * 合法面试方向：与 Python 出题官的 direction 归一化口径、Qdrant payload 的 direction 过滤值逐字一致
     */
    private static final Set<String> VALID_DIRECTIONS =
            Set.of("后端开发", "前端开发", "物联网开发", "大数据");

    /**
     * 查询当前用户档案
     *
     * @param username 登录用户名（值=邮箱）
     * @return 档案信息
     */
    @Override
    public UserProfileRespDTO getProfile(String username) {
        // （1）按登录用户名取用户（已注销的不算）
        UserDO user = requireUser(username);
        // （2）组装响应
        UserProfileRespDTO resp = new UserProfileRespDTO();
        resp.setDirection(user.getDirection());
        return resp;
    }

    /**
     * 更新面试方向（四方向白名单校验）
     *
     * @param direction 方向取值
     * @param username  登录用户名
     */
    @Override
    public void updateDirection(String direction, String username) {
        // （1）白名单校验：脏值入库会让出题静默降级，必须在写入口拦掉
        if(direction == null || !VALID_DIRECTIONS.contains(direction)) {
            throw new ClientException("方向取值非法，合法值：" + VALID_DIRECTIONS);
        }
        // （2）按用户名定位用户
        UserDO target = requireUser(username);
        // （3）只更新 direction 一列（MyBatis-Plus 默认 NOT_NULL 策略，其余字段不参与 SQL）
        UserDO update = new UserDO();
        update.setId(target.getId());
        update.setDirection(direction);
        updateById(update);
        log.info("面试方向已更新 username={} direction={}", username, direction);
    }

    /**
     * 按用户名取未删除用户，取不到即视为非法请求
     */
    private UserDO requireUser(String username) {
        UserDO user = lambdaQuery()
                .eq(UserDO::getUsername, username)
                .eq(UserDO::getDelFlag, 0)
                .one();
        if(user == null) {
            throw new ClientException("用户记录不存在", UserErrorCodeEnum.USER_NULL);
        }
        return user;
    }
}
