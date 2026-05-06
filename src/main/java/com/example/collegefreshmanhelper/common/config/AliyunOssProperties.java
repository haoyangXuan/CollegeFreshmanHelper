package com.example.collegefreshmanhelper.common.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "storage.aliyun.oss")
public class AliyunOssProperties {

    private boolean enabled = false;

    private String endpoint;

    private String accessKeyId;

    private String accessKeySecret;

    private String bucketName;

    /**
     * OSS Bucket 所在地域编码，例如 cn-beijing。
     */
    private String regionId;

    /**
     * 可选自定义访问域名，例如 https://static.example.com。
     * 如果未配置，则默认拼接 bucket + endpoint 的公网访问地址。
     */
    private String publicUrlBase;

    /**
     * OSS 内头像目录前缀，默认统一放到 avatars/ 下。
     */
    private String avatarPrefix = "avatars";

    /**
     * 头像最大体积，默认 2MB。
     */
    private long avatarMaxSizeBytes = 2 * 1024 * 1024L;

    /**
     * 帖子图片临时目录前缀。
     */
    private String postImageTempPrefix = "post-images/temp";

    /**
     * 帖子图片正式目录前缀。
     */
    private String postImagePublishedPrefix = "post-images/published";

    /**
     * 单图大小限制，默认 5MB。
     */
    private long postImageMaxSizeBytes = 5 * 1024 * 1024L;

    /**
     * 单帖最多上传图片张数。
     */
    private int postImageMaxCountPerPost = 6;

    /**
     * 单用户每日最多上传图片张数。
     */
    private int postImageDailyLimit = 30;

    /**
     * 短时间窗口内单用户最多上传次数。
     */
    private int postImageUploadRateLimitCount = 6;

    /**
     * 短时间窗口大小，单位秒。
     */
    private int postImageUploadRateLimitWindowSeconds = 60;

    /**
     * 临时图片保留时长，单位小时。
     */
    private int postImageTempExpireHours = 24;

    /**
     * 临时图片清理任务 cron。
     */
    private String postImageCleanupCron = "0 0 * * * ?";
}
