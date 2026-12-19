package com.banma.interview.agent.service;

import com.banma.interview.agent.api.io.resp.AgentFileUploadRespDTO;
import com.banma.interview.agent.dao.entity.AgentFileAssetDO;
import com.banma.interview.interview.api.io.resp.ResumeListRespDTO;
import com.baomidou.mybatisplus.extension.service.IService;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 简历文件资产服务：MinIO 存文件本体，MySQL 存元数据。
 *
 * <p>三条边界约定：上传在事务外（慢网不占数据库连接）、落库进短事务、落库失败补偿删对象；
 * 删除先删对象再删行，旧预签名链接立即失效。</p>
 */
public interface AgentFileAssetService extends IService<AgentFileAssetDO> {

    /**
     * 保存文件资产记录并返回访问地址。
     *
     * @param bizType  业务类型（简历传 resume，空值按 general 处理）
     * @param username 登录用户名（= 邮箱，归属依据）
     * @param file     上传的 PDF 文件
     * @return 含预签名 fileUrl 的上传结果
     */
    AgentFileUploadRespDTO uploadAndPersist(String bizType, String username, MultipartFile file);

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
     * 取某份简历的「入库地址」（{@code minio://{bucket}/{key}}），并校验归属。
     *
     * <p>调用方（出题官）用它把简历引用落库；记录不存在说明简历已被删除或不属于当前用户，
     * 直接抛业务异常——这就是悬空引用的处理点。</p>
     *
     * @param id       简历 id
     * @param username 登录用户名（归属校验）
     * @return 对象键 {@code minio://{bucket}/{key}}
     */
    String requireResumeStorageRef(Long id, String username);

    /**
     * 物理删除简历：先删 MinIO 对象（旧链接立即失效），再删记录；
     * 删的是默认简历时顺延最新一份为默认。
     *
     * @param id       简历 id
     * @param username 登录用户名（归属校验）
     */
    void deleteResume(Long id, String username);
}
