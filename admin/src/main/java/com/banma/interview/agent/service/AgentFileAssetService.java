package com.banma.interview.agent.service;

import com.banma.interview.interview.api.io.resp.ResumeListRespDTO;
import com.baomidou.mybatisplus.extension.service.IService;
import com.banma.interview.agent.api.io.resp.AgentFileUploadRespDTO;
import com.banma.interview.agent.dao.entity.AgentFileAssetDO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface AgentFileAssetService extends IService<AgentFileAssetDO> {

    /**
     * 保存文件资产记录并返回文件访问地址等信息。
     */
    AgentFileUploadRespDTO uploadAndPersist(String sessionId, String bizType, String username, MultipartFile file);

    /**
     * 查询某用户的简历列表（按更新时间倒序）。
     *
     * @param username 登录用户名（= 邮箱）
     * @return 含预签名预览地址的列表
     */
    List<ResumeListRespDTO> listResumes(String username);

    /**
     * 设为默认简历：先把该用户其他简历的默认位清零，再置位目标。
     *
     * @param id       简历 id
     * @param username 登录用户名（归属校验）
     */
    void setDefaultResume(Long id, String username);

    /**
     * 逻辑删除简历；若删的是默认简历，顺延最新一份为默认。
     *
     * @param id       简历 id
     * @param username 登录用户名（归属校验）
     */
    void deleteResume(Long id, String username);
}
