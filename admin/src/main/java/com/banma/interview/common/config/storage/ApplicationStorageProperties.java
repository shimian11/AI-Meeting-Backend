package com.banma.interview.common.config.storage;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.nio.file.Path;

/**
 * 上传文件、临时音频文件与日志的运行时存储配置。
 */
@Data
@Component
@ConfigurationProperties(prefix = "banma-interview.storage")
public class ApplicationStorageProperties {

    private String baseDir;

    private String uploadTempDir;

    private String audioTempDir;

    private String logDir;

    public Path getBasePath() {
        return Path.of(baseDir).toAbsolutePath().normalize();
    }

    public Path getUploadTempPath() {
        return Path.of(uploadTempDir).toAbsolutePath().normalize();
    }

    public Path getAudioTempPath() {
        return Path.of(audioTempDir).toAbsolutePath().normalize();
    }

    public Path getLogPath() {
        return Path.of(logDir).toAbsolutePath().normalize();
    }
}
