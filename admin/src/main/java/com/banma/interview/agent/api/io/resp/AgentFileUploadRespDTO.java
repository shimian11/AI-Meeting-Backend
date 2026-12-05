package com.banma.interview.agent.api.io.resp;

import lombok.Data;

import java.util.Date;

/**
 * 文件上传响应：返回记录 id 与当前现签的访问地址。
 *
 * <p>fileUrl 是预签名地址（默认 7 天有效），只用于「当场打开」；
 * 长期引用请用 id 重新申请，不要把该 URL 落库。</p>
 */
@Data
public class AgentFileUploadRespDTO {

    /** 文件记录唯一标识 ID */
    private Long id;

    /** 业务类型，用于区分文件所属的业务场景 */
    private String bizType;

    /** 文件名 */
    private String fileName;

    /** 文件大小（字节） */
    private Long fileSize;

    /** 文件访问地址（现签，默认 7 天有效） */
    private String fileUrl;

    /** 创建时间 */
    private Date createTime;
}
