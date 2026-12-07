package com.banma.interview.agent.service.impl;

import cn.hutool.core.util.StrUtil;
import com.banma.interview.agent.api.io.resp.AgentFileUploadRespDTO;
import com.banma.interview.agent.dao.entity.AgentFileAssetDO;
import com.banma.interview.agent.dao.mapper.AgentFileAssetMapper;
import com.banma.interview.agent.service.AgentFileAssetService;
import com.banma.interview.common.convention.exception.ClientException;
import com.banma.interview.common.enums.FileErrorCodeEnum;
import com.banma.interview.interview.api.io.resp.ResumeListRespDTO;
import com.banma.interview.storage.infrastructure.MinioProperties;
import com.banma.interview.storage.infrastructure.MinioStorageService;
import com.banma.interview.storage.infrastructure.ResumeStorageRefService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.UUID;

/**
 * 简历文件资产服务实现：MinIO 存文件本体，MySQL 存元数据。
 *
 * <p>事务边界：MinIO 上传与预签名都在事务外，只有落库进短事务；
 * 落库失败补偿删除对象；删除先删对象再删行，旧预签名链接立即失效</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AgentFileAssetServiceImpl extends ServiceImpl<AgentFileAssetMapper, AgentFileAssetDO>
        implements AgentFileAssetService {

    /** 未指定业务类型时的默认值 */
    private static final String DEFAULT_BIZ_TYPE = "general";
    /** 简历扩展名（一期只收 PDF） */
    private static final String RESUME_EXT = "pdf";
    /** 简历业务类型（上传时前端带 bizType=resume，列表按它过滤） */
    private static final String BIZ_TYPE_RESUME = "resume";
    /** 简历大小上限：20MB */
    private static final long MAX_RESUME_SIZE = 20L * 1024 * 1024;
    /** PDF 文件头魔数 */
    private static final String PDF_MAGIC = "%PDF-";

    /** MinIO 对象存储能力（上传 / 现签 / 删除） */
    private final MinioStorageService minioStorageService;
    /** MinIO 配置（简历桶名、预签名有效期） */
    private final MinioProperties minioProperties;
    /** 短事务落库（独立 Bean，避免自调用导致事务失效） */
    private final AgentFileAssetPersistService persistService;
    /** 简历地址归一化：对象键 ↔ minio:// 地址（K35） */
    private final ResumeStorageRefService resumeStorageRefService;

    /**
     * 保存文件资产记录并返回访问地址。
     *
     * <p>步骤：校验 → 上传 MinIO（事务外）→ 组装实体 → 短事务落库（失败补偿删对象）→ 现签 URL。</p>
     */
    @Override
    public AgentFileUploadRespDTO uploadAndPersist(String bizType, String username, MultipartFile file) {
        // （1）校验非空与文件内容（大小 / 扩展名 / 文件头）
        if (file == null || file.isEmpty()) {
            throw new ClientException("上传文件为空", FileErrorCodeEnum.FILE_EMPTY);
        }
        validateResumeFile(file);

        // （2）上传 MinIO（事务外，慢网不占数据库连接）
        String originalFileName = normalizeFileName(file.getOriginalFilename());
        String objectKey = buildResumeObjectKey(extractFileExt(originalFileName));
        String bucket = minioProperties.getBucketResume();
        try (InputStream in = file.getInputStream()) {
            minioStorageService.ensureBucket(bucket);
            minioStorageService.upload(bucket, objectKey, in, file.getSize(), MediaType.APPLICATION_PDF_VALUE);
        } catch (IOException ex) {
            log.error("读取上传文件失败, fileName={}", originalFileName, ex);
            throw new ClientException("读取上传文件失败", FileErrorCodeEnum.FILE_READ_FAILED);
        }

        // （3）组装落库实体
        Date now = new Date();
        AgentFileAssetDO fileAssetDO = new AgentFileAssetDO();
        fileAssetDO.setUserName(StrUtil.blankToDefault(username, "unknown"));
        fileAssetDO.setBizType(StrUtil.blankToDefault(bizType, DEFAULT_BIZ_TYPE));
        fileAssetDO.setFileName(originalFileName);
        fileAssetDO.setFileSize(file.getSize());
        fileAssetDO.setMinioKey(objectKey);
        fileAssetDO.setCreateTime(now);
        fileAssetDO.setUpdateTime(now);

        // （4）短事务落库；了哟库失败就删minio对象，避免孤儿文件
        try {
            persistService.persist(fileAssetDO);
        } catch (RuntimeException ex) {
            deleteObjectQuietly(bucket, objectKey, ex);
            throw ex;
        }
        log.info("简历上传成功, username={}, id={}, size={}, key={}",
                fileAssetDO.getUserName(), fileAssetDO.getId(), file.getSize(), objectKey);

        // （5）组装返回（fileUrl 现签，前端可直接打开）
        AgentFileUploadRespDTO respDTO = new AgentFileUploadRespDTO();
        respDTO.setId(fileAssetDO.getId());
        respDTO.setBizType(fileAssetDO.getBizType());
        respDTO.setFileName(fileAssetDO.getFileName());
        respDTO.setFileSize(fileAssetDO.getFileSize());
        respDTO.setFileUrl(minioStorageService.presignedGetUrl(bucket, objectKey, null));
        respDTO.setCreateTime(fileAssetDO.getCreateTime());
        return respDTO;
    }

    /**
     * 查询某用户的简历列表（按更新时间倒序）。
     */
    @Override
    public List<ResumeListRespDTO> listResumes(String username) {
        List<AgentFileAssetDO> resumes = lambdaQuery().eq(AgentFileAssetDO::getUserName, username)
                .eq(AgentFileAssetDO::getBizType, BIZ_TYPE_RESUME)
                .orderByDesc(AgentFileAssetDO::getUpdateTime)
                .list();
        log.debug("查询简历列表, username={}, size={}", username, resumes.size());

        return resumes.stream().map(resume -> {
            ResumeListRespDTO respDTO = new ResumeListRespDTO();
            respDTO.setId(resume.getId());
            respDTO.setFileName(resume.getFileName());
            respDTO.setFileSize(resume.getFileSize());
            respDTO.setUpdateTime(resume.getUpdateTime());
            respDTO.setIsDefault(resume.getIsDefault());
            if (StrUtil.isNotBlank(resume.getMinioKey())) {
                respDTO.setPreviewUrl(minioStorageService.presignedGetUrl(
                        minioProperties.getBucketResume(), resume.getMinioKey(), null));
            }
            return respDTO;
        }).toList();
    }

    /**
     * 设为默认简历：先把该用户其他简历的默认位清零，再置位目标。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void setDefaultResume(Long id, String username) {
        // （1）校验归属
        AgentFileAssetDO target = requireOwnedResume(id, username);
        // （2）清空其他简历的默认位
        lambdaUpdate().eq(AgentFileAssetDO::getUserName, username)
                .eq(AgentFileAssetDO::getBizType, BIZ_TYPE_RESUME)
                .set(AgentFileAssetDO::getIsDefault, 0)
                .update();
        // （3）置位目标
        target.setIsDefault(1);
        target.setUpdateTime(new Date());
        updateById(target);
        log.info("默认简历已切换, id={}, username={}", id, username);
    }

    /**
     * 取某份简历的「入库地址」（{@code minio://{bucket}/{key}}），并校验归属。
     *
     * <p>悬空引用在这里收口：记录已被删除或不属于当前用户时直接报错，
     * 避免把空值或死链写进面试会话。</p>
     */
    @Override
    public String requireResumeStorageRef(Long id, String username) {
        // （1）归属校验（不存在即抛「简历不存在或无权访问」）
        AgentFileAssetDO resume = requireOwnedResume(id, username);
        // （2）对象键缺失属于脏数据，明确报错而不是写空
        if (StrUtil.isBlank(resume.getMinioKey())) {
            log.error("简历记录缺少对象键, id={}, username={}", id, username);
            throw new ClientException("简历文件缺失，请重新上传", FileErrorCodeEnum.FILE_NOT_FOUND);
        }
        return resumeStorageRefService.buildResumeStorageRef(resume.getMinioKey());
    }

    /**
     * 物理删除简历：先删对象（旧链接立即失效），再短事务删库并顺延默认。
     *
     * <p>顺序不能反：先删行会让对象失去引用，变成永远查不到的垃圾；
     * 对象删除失败直接抛出，记录保留、用户可重试。</p>
     */
    @Override
    public void deleteResume(Long id, String username) {
        // （1）归属校验
        AgentFileAssetDO target = requireOwnedResume(id, username);

        // （2）先删对象：失败即抛出，库不动
        if (StrUtil.isNotBlank(target.getMinioKey())) {
            minioStorageService.delete(minioProperties.getBucketResume(), target.getMinioKey());
            log.info("简历对象已删除, id={}, key={}", id, target.getMinioKey());
        }

        // （3）短事务删库 + 默认顺延
        persistService.removeAndPromoteDefault(target.getId(), username);
    }

    /**
     * 校验简历归属，取不到即认为无权访问。
     *
     * @param id       简历 id
     * @param username 登录用户名
     * @return 归属该用户的简历记录
     */
    private AgentFileAssetDO requireOwnedResume(Long id, String username) {
        AgentFileAssetDO resume = lambdaQuery().eq(AgentFileAssetDO::getId, id)
                .eq(AgentFileAssetDO::getUserName, username)
                .eq(AgentFileAssetDO::getBizType, BIZ_TYPE_RESUME)
                .one();
        if (resume == null) {
            log.warn("简历不存在或无权访问, id={}, username={}", id, username);
            throw new ClientException("简历不存在或无权访问", FileErrorCodeEnum.FILE_NOT_FOUND);
        }
        return resume;
    }

    /**
     * 补偿删除对象：失败只记错误日志，由人工/对账清理，不能掩盖原始异常。
     *
     * @param bucket    桶名
     * @param objectKey 对象键
     * @param cause     触发补偿的原始异常（作为日志上下文）
     */
    private void deleteObjectQuietly(String bucket, String objectKey, RuntimeException cause) {
        try {
            minioStorageService.delete(bucket, objectKey);
            log.warn("落库失败，已补偿删除minio对象 bucket={}, key={}", bucket, objectKey, cause);
        } catch (Exception deleteEx) {
            log.error("补偿删除对象失败，需人工清理 bucket={}, key={}", bucket, objectKey, deleteEx);
        }
    }

    /**
     * 校验简历：大小、扩展名、文件头三重校验。
     *
     * @param file 上传的简历文件
     */
    private void validateResumeFile(MultipartFile file) {
        // （1）大小
        if (file.getSize() > MAX_RESUME_SIZE) {
            log.warn("简历超出大小上限, size={}, fileName={}", file.getSize(), file.getOriginalFilename());
            throw new ClientException("简历不能超过 20MB", FileErrorCodeEnum.FILE_TOO_LARGE);
        }
        // （2）扩展名
        String ext = extractFileExt(normalizeFileName(file.getOriginalFilename()));
        if (!RESUME_EXT.equals(ext)) {
            log.warn("简历扩展名不支持, ext={}, fileName={}", ext, file.getOriginalFilename());
            throw new ClientException("暂时只支持 PDF 简历", FileErrorCodeEnum.FILE_TYPE_UNSUPPORTED);
        }
        // （3）文件头
        try (InputStream in = file.getInputStream()) {
            byte[] head = new byte[PDF_MAGIC.length()];
            int read = in.read(head);
            if (read < head.length || !PDF_MAGIC.equals(new String(head, StandardCharsets.US_ASCII))) {
                log.warn("文件内容不是有效 PDF, fileName={}", file.getOriginalFilename());
                throw new ClientException("文件内容不是有效的 PDF", FileErrorCodeEnum.FILE_CONTENT_INVALID);
            }
        } catch (IOException ex) {
            log.error("读取文件头失败, fileName={}", file.getOriginalFilename(), ex);
            throw new ClientException("读取上传文件失败", FileErrorCodeEnum.FILE_READ_FAILED);
        }
    }

    /**
     * 生成简历对象键 `resume/{yyyyMM}/{uuid}.{ext}`。
     *
     * @param ext 扩展名
     * @return 对象键
     */
    private String buildResumeObjectKey(String ext) {
        String month = new SimpleDateFormat("yyyyMM").format(new Date());
        String suffix = StrUtil.isBlank(ext) ? RESUME_EXT : ext;
        return String.format("resume/%s/%s.%s", month, UUID.randomUUID(), suffix);
    }

    /**
     * 规整文件名：空值生成带时间戳的默认名称，否则去除首尾空白。
     *
     * @param originalFileName 原始文件名
     * @return 规整后的文件名
     */
    private String normalizeFileName(String originalFileName) {
        if (StrUtil.isBlank(originalFileName)) {
            return "unknown_" + System.currentTimeMillis();
        }
        return originalFileName.trim();
    }

    /**
     * 提取文件扩展名并转小写，无扩展名时返回 null。
     *
     * @param fileName 文件名
     * @return 小写扩展名或 null
     */
    private String extractFileExt(String fileName) {
        if (StrUtil.isBlank(fileName)) {
            return null;
        }
        int idx = fileName.lastIndexOf('.');
        if (idx < 0 || idx == fileName.length() - 1) {
            return null;
        }
        return fileName.substring(idx + 1).toLowerCase();
    }
}
