package com.banma.interview.agent.api;

import com.banma.interview.agent.api.io.resp.AgentFileUploadRespDTO;
import com.banma.interview.agent.service.AgentFileAssetService;
import com.banma.interview.common.convention.annotation.CurrentUser;
import com.banma.interview.common.convention.result.Result;
import com.banma.interview.common.convention.result.Results;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 文件上传接口
 *
 * <p>业务归属由登录态决定（{@code @CurrentUser}），因此不再接收 sessionId——
 * 简历是「用户维度」资产，不是「某场面试」的附件。</p>
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/banma/v1/agents/files")
public class AgentFileController {

    /** 简历文件资产服务 */
    private final AgentFileAssetService agentFileAssetService;

    /**
     * 上传简历文件。
     *
     * @param bizType  业务类型（简历传 resume）
     * @param file     文件本体（multipart）
     * @param username 当前登录用户名（= 邮箱）
     * @return 文件记录 id 与现签访问地址
     */
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<AgentFileUploadRespDTO> upload(
            @RequestParam(value = "bizType", required = false) String bizType,
            @RequestPart("file") MultipartFile file,
            @CurrentUser String username) {
        log.info("收到文件上传请求, username={}, bizType={}, fileName={}, size={}",
                username, bizType, file == null ? null : file.getOriginalFilename(),
                file == null ? 0L : file.getSize());
        return Results.success(agentFileAssetService.uploadAndPersist(bizType, username, file));
    }
}
