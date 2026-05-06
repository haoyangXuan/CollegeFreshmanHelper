package com.example.collegefreshmanhelper.forum.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 阿里云图片审核配置。
 *
 * <p>当前用于论坛帖子配图审核，走同步审核链路。
 */
@Data
@ConfigurationProperties(prefix = "moderation.aliyun.image")
public class AliyunImageModerationProperties {

    private boolean enabled = false;

    private String accessKeyId;

    private String accessKeySecret;

    private String endpoint = "green-cip.cn-shanghai.aliyuncs.com";

    /**
     * 推荐使用阿里云图片基线审核服务。
     */
    private String service = "baselineCheck";

    private Integer readTimeoutMillis = 5000;

    private boolean fallbackToReviewOnError = true;
}
