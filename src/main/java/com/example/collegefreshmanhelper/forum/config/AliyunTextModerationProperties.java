package com.example.collegefreshmanhelper.forum.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * 阿里云文本审核配置。
 *
 * <p>当前仅服务于论坛发帖文本审核，后续若要扩展到评论审核，
 * 可以继续复用这组配置与调用服务。
 */
@Data
@ConfigurationProperties(prefix = "moderation.aliyun")
public class AliyunTextModerationProperties {

    /**
     * 是否启用阿里云文本审核。
     */
    private boolean enabled = false;

    /**
     * 阿里云 AccessKey ID。
     */
    private String accessKeyId;

    /**
     * 阿里云 AccessKey Secret。
     */
    private String accessKeySecret;

    /**
     * 阿里云内容安全服务接入点。
     */
    private String endpoint = "green-cip.cn-shanghai.aliyuncs.com";

    /**
     * 审核场景。
     *
     * <p>默认使用帖子发帖场景，便于后续按业务隔离策略。
     */
    private String service = "post_text";

    /**
     * 单次请求超时时间，单位毫秒。
     */
    private Integer readTimeoutMillis = 3000;

    /**
     * 阿里审核调用失败时是否降级为待人工审核。
     *
     * <p>线上建议保持 true，避免审核服务异常时直接放行文本。
     */
    private boolean fallbackToReviewOnError = true;

    /**
     * 直接驳回的高风险标签。
     */
    private List<String> rejectLabels = List.of("porn", "terrorism", "politics", "abuse", "ad", "flood", "contraband");

}
