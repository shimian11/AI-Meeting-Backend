package com.banma.interview.storage.infrastructure;

import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import okhttp3.HttpUrl;
import org.springframework.stereotype.Service;

import java.util.List;

import org.springframework.util.StringUtils;

/**
 * 简历地址的双向归一化：入库存对象键，出口现签预签名url。
 * 解决预签名 URL 是 7 天有效的短期凭证，直接落库会在过期后变成死链的问题
 * <ul>
 *   <li>写库：{@link #toStorageRef} 把预签名 URL 还原成 {@code minio://{bucket}/{key}}</li>
 *   <li>出口：{@link #toAccessibleUrl} 把 {@code minio://} 现签成可访问 URL</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ResumeStorageRefService {

    /** 对象键前缀（逻辑地址协议） */
    private static final String MINIO_SCHEME = "minio://";

    /** 简历桶名与预签名能力 */
    private final MinioProperties minioProperties;
    /** MinIO 现签能力 */
    private final MinioStorageService minioStorageService;

    /**
     * 把任意简历地址归一化为「入库形态」。
     */
    public String toStorageRef(String url) {
        // （1）空值与已归一化的直接返回
        if (StrUtil.isBlank(url)) {
            return url;
        }
        String trimmed = url.trim();
        if (trimmed.startsWith(MINIO_SCHEME)) {
            return trimmed;
        }
        // （2）非 http(s) 的外部串不做转换
        if (!StringUtils.startsWithIgnoreCase(trimmed, "http") &&
                !StringUtils.startsWithIgnoreCase(trimmed, "https")) {
            return trimmed;
        }
        // （3）解析 path：MinIO 路径风格为 /{bucket}/{key...}
        HttpUrl parsed = HttpUrl.parse(trimmed);
        if (parsed == null) {
            log.warn("简历地址无法解析，按原值入库, url={}", trimmed);
            return trimmed;
        }
        List<String> segments = parsed.pathSegments();
        if (segments.size() < 2) {
            return trimmed;
        }
        String bucket = segments.get(0);
        if (!bucket.equals(minioProperties.getBucketResume())) {
            // 其他桶或外部存储：保持原样，不猜测
            return trimmed;
        }
        String objectKey = String.join("/", segments.subList(1, segments.size()));
        String storageRef = MINIO_SCHEME + bucket + "/" + objectKey;
        log.info("简历地址已归一化为对象键, bucket={}, key={}", bucket, objectKey);
        return storageRef;
    }

    /**
     * 由对象键拼出入库形态的地址。
     */
    public String buildResumeStorageRef(String objectKey) {
        return MINIO_SCHEME + minioProperties.getBucketResume() + "/" + objectKey;
    }

    /**
     * 把「入库形态」转成可访问 URL（预签名）。
     */
    public String toAccessibleUrl(String storageRef) {
        // （1）空值与非 minio 协议（历史数据）直接返回
        if (StrUtil.isBlank(storageRef)) {
            return storageRef;
        }
        String trimmed = storageRef.trim();
        if (!trimmed.startsWith(MINIO_SCHEME)) {
            return trimmed;
        }
        // （2）拆出桶与对象键
        String rest = trimmed.substring(MINIO_SCHEME.length());
        int idx = rest.indexOf('/');
        if (idx <= 0 || idx == rest.length() - 1) {
            log.warn("对象键格式非法，按原值返回, ref={}", trimmed);
            return trimmed;
        }
        String bucket = rest.substring(0, idx);
        String objectKey = rest.substring(idx + 1);
        // （3）现签
        return minioStorageService.presignedGetUrl(bucket, objectKey, null);
    }
}
