package com.banma.interview.interview.api.io.resp;

import lombok.Data;

import java.util.Date;

/**
 * 档案页简历列表项。
 */
@Data
public class ResumeListRespDTO {

    /**
     * 简历 id
     */
    private Long id;

    /** 文件名 */
    private String fileName;

    /** 字节数 */
    private Long fileSize;

    /** 更新时间 */
    private Date updateTime;

    /** 是否默认：0 否 1 是 */
    private Integer isDefault;

    /**
     * 预签名预览地址（<b>7 天有效</b>）。
     *
     * <p><b>前端约定</b>：每次进档案页都要重新调本接口拿新 URL，
     * <b>不要把这串 URL 缓存到 localStorage / Pinia 持久化</b>——
     * 预签名是「签发即固定」的字符串，过期不会自动刷新（MinIO 直接返回 AccessDenied）。</p>
     */
    private String previewUrl;
}
