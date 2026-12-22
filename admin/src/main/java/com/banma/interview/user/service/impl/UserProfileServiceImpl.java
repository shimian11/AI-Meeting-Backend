package com.banma.interview.user.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.banma.interview.common.convention.exception.ClientException;
import com.banma.interview.common.enums.UserErrorCodeEnum;
import com.banma.interview.user.api.io.req.JobTargetCreateReqDTO;
import com.banma.interview.user.api.io.resp.JobTargetRespDTO;
import com.banma.interview.user.api.io.resp.UserProfileRespDTO;
import com.banma.interview.user.dao.entity.JobTargetDO;
import com.banma.interview.user.dao.entity.UserDO;
import com.banma.interview.user.dao.mapper.JobTargetMapper;
import com.banma.interview.user.dao.mapper.UserMapper;
import com.banma.interview.user.service.UserProfileService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

/**
 * 用户档案服务实现：面试方向 + 目标岗位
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
            Set.of("后端开发", "前端开发", "Agent应用开发", "AI全栈开发");

    /**
     * 岗位进度五态：与前端 JOB_STATUS_TONE 的键逐字一致
     */
    private static final Set<String> VALID_JOB_STATUSES =
            Set.of("意向", "已投递", "面试中", "已拿offer", "已挂");

    /**
     * 岗位默认进度：新增岗位默认是「意向」（想去但还没投）
     */
    private static final String DEFAULT_JOB_STATUS = "意向";

    private final JobTargetMapper jobTargetMapper;

    @Override
    public UserProfileRespDTO getProfile(Long userId) {
        // （1）取用户（校验存在且未注销）
        UserDO user = requireUser(userId);
        // （2）组装响应：方向 + 岗位列表
        UserProfileRespDTO resp = new UserProfileRespDTO();
        resp.setDirection(user.getDirection());
        resp.setJobs(listJobs(userId));
        return resp;
    }

    @Override
    public void updateDirection(String direction, Long userId) {
        // （1）白名单校验：脏值入库会让出题静默降级，必须在写入口拦掉
        if(direction == null || !VALID_DIRECTIONS.contains(direction)) {
            throw new ClientException("方向取值非法，合法值：" + VALID_DIRECTIONS);
        }
        // （2）定位用户
        UserDO target = requireUser(userId);
        // （3）只更新 direction 一列（MyBatis-Plus 默认 NOT_NULL 策略，其余字段不参与 SQL）
        UserDO update = new UserDO();
        update.setId(target.getId());
        update.setDirection(direction);
        updateById(update);
        log.info("面试方向已更新 userId={} direction={}", userId, direction);
    }

    @Override
    public List<JobTargetRespDTO> listJobs(Long userId) {
        // （1）按用户查岗位，创建时间倒序（最新在前）
        List<JobTargetDO> rows = jobTargetMapper.selectList(Wrappers.lambdaQuery(JobTargetDO.class)
                .eq(JobTargetDO::getUserId, userId)
                .orderByDesc(JobTargetDO::getCreateTime));
        // （2）逐行转响应
        return rows.stream().map(this::toJobResp).toList();
    }

    @Override
    public JobTargetRespDTO createJob(JobTargetCreateReqDTO req, Long userId) {
        // （1）必填校验：公司与岗位
        if(req == null || StrUtil.isBlank(req.getCompany()) || StrUtil.isBlank(req.getRole())) {
            throw new ClientException("公司与岗位为必填项");
        }
        // （2）进度校验：空则默认「意向」，非空必须在五态内
        String status = StrUtil.isBlank(req.getStatus()) ? DEFAULT_JOB_STATUS : req.getStatus().trim();
        if(!VALID_JOB_STATUSES.contains(status)) {
            throw new ClientException("岗位进度非法，合法值：" + VALID_JOB_STATUSES);
        }
        // （3）落库：createTime / updateTime 由 MyMetaObjectHandler 自动填充
        JobTargetDO row = new JobTargetDO();
        row.setUserId(userId);
        row.setCompany(req.getCompany().trim());
        row.setRole(req.getRole().trim());
        row.setCity(StrUtil.trimToNull(req.getCity()));
        row.setStatus(status);
        jobTargetMapper.insert(row);
        log.info("目标岗位已新增 userId={} id={} company={}", userId, row.getId(), row.getCompany());
        // （4）返回完整对象：前端直接插入列表，不必再拉一次
        return toJobResp(row);
    }

    @Override
    public void deleteJob(Long id, Long userId) {
        // （1）按 id + userId 删除，归属校验与删除一步完成（物理删）
        int rows = jobTargetMapper.delete(Wrappers.lambdaQuery(JobTargetDO.class)
                .eq(JobTargetDO::getId, id)
                .eq(JobTargetDO::getUserId, userId));
        if(rows == 0) {
            throw new ClientException("岗位不存在或无权访问");
        }
        log.info("目标岗位已删除 userId={} id={}", userId, id);
    }

    @Override
    public void updateJobStatus(Long id, String status, Long userId) {
        // （1）白名单校验：与新增共用同一组枚举
        if(status == null || !VALID_JOB_STATUSES.contains(status)) {
            throw new ClientException("岗位进度非法，合法值：" + VALID_JOB_STATUSES);
        }
        // （2）条件更新：id + userId 一步完成归属校验，命中 0 行即不存在或无权
        JobTargetDO update = new JobTargetDO();
        update.setStatus(status);
        int rows = jobTargetMapper.update(update, Wrappers.lambdaUpdate(JobTargetDO.class)
                .eq(JobTargetDO::getId, id)
                .eq(JobTargetDO::getUserId, userId));
        if(rows == 0) {
            throw new ClientException("岗位不存在或无权访问");
        }
        log.info("目标岗位进度已更新 userId={} id={} status={}", userId, id, status);
    }

    /**
     * DO 转响应：id 由 JacksonConfig 序列化为字符串，createTime 为毫秒时间戳
     */
    private JobTargetRespDTO toJobResp(JobTargetDO row) {
        JobTargetRespDTO dto = new JobTargetRespDTO();
        dto.setId(row.getId());
        dto.setCompany(row.getCompany());
        dto.setRole(row.getRole());
        dto.setCity(row.getCity());
        dto.setStatus(row.getStatus());
        dto.setCreateTime(row.getCreateTime());
        return dto;
    }

    /**
     * 按主键取未注销用户，取不到即视为非法请求
     */
    private UserDO requireUser(Long userId) {
        UserDO user = userId == null ? null : getById(userId);
        if(user == null || Integer.valueOf(1).equals(user.getDelFlag())) {
            throw new ClientException("用户记录不存在", UserErrorCodeEnum.USER_NULL);
        }
        return user;
    }
}
