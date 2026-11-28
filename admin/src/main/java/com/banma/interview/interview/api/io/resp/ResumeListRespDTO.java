package com.banma.interview.interview.api.io.resp;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.util.Date;

/**
 * 档案页简历列表项。
 */
@Data
public class ResumeListRespDTO {

    /**
     * 简历 id。
     *
     * <p><b>为什么序列化成字符串</b>：`agent_file_asset.id` 是 19 位大整数（雪花风格自增起点），
     * 超出 JavaScript `Number.MAX_SAFE_INTEGER`（16 位）。直接给数字会被 JS 四舍五入，
     * 前端再拿它调删除/设默认接口时就查不到记录（表现为「简历不存在或无权访问」）。</p>
     */
    @JsonSerialize(using = ToStringSerializer.class)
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
