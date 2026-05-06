package com.example.collegefreshmanhelper.forum.service.impl;

import com.aliyun.green20220302.Client;
import com.aliyun.green20220302.models.ImageModerationRequest;
import com.aliyun.green20220302.models.ImageModerationResponse;
import com.aliyun.green20220302.models.ImageModerationResponseBody;
import com.aliyun.teaopenapi.models.Config;
import com.example.collegefreshmanhelper.common.config.AliyunOssProperties;
import com.example.collegefreshmanhelper.forum.config.AliyunImageModerationProperties;
import com.example.collegefreshmanhelper.forum.config.AliyunTextModerationProperties;
import com.example.collegefreshmanhelper.forum.service.ImageModerationService;
import com.example.collegefreshmanhelper.forum.vo.ImageModerationResult;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class AliyunImageModerationServiceImpl implements ImageModerationService {

    private final AliyunImageModerationProperties properties;
    private final AliyunTextModerationProperties textModerationProperties;
    private final AliyunOssProperties ossProperties;
    private final ObjectMapper objectMapper;

    @Override
    public boolean isAvailable() {
        return properties.isEnabled()
                && StringUtils.hasText(resolveAccessKeyId())
                && StringUtils.hasText(resolveAccessKeySecret())
                && StringUtils.hasText(resolveEndpoint());
    }

    @Override
    public ImageModerationResult moderatePostImage(String bucketName, String objectKey, String regionId) {
        if (!isAvailable()) {
            return ImageModerationResult.review("图片审核未启用，需人工审核", List.of());
        }
        if (!StringUtils.hasText(bucketName) || !StringUtils.hasText(objectKey) || !StringUtils.hasText(regionId)) {
            return fallbackOnError("图片审核失败: OSS bucket/object/region 参数不完整");
        }
        try {
            ImageModerationResponse response = buildClient().imageModeration(buildRequest(bucketName, objectKey, regionId));
            ImageModerationResponseBody body = response.getBody();
            if (body == null || body.getCode() == null) {
                return fallbackOnError("图片审核失败: response body 为空");
            }
            if (body.getCode() != 200) {
                return fallbackOnError("图片审核失败: code=" + body.getCode() + ", message=" + safeMessage(body.getMsg()));
            }
            if (body.getData() == null) {
                return fallbackOnError("图片审核失败: data 为空");
            }
            List<ImageModerationResponseBody.ImageModerationResponseBodyDataResult> results = body.getData().getResult();
            if (results == null || results.isEmpty()) {
                return fallbackOnError("图片审核返回空结果");
            }

            List<String> labels = new ArrayList<>();
            List<String> descriptions = new ArrayList<>();
            boolean hasReject = false;
            boolean hasReview = false;
            for (ImageModerationResponseBody.ImageModerationResponseBodyDataResult result : results) {
                if (result == null) {
                    continue;
                }
                if (StringUtils.hasText(result.getLabel())) {
                    labels.add(result.getLabel().trim().toLowerCase(Locale.ROOT));
                }
                if (StringUtils.hasText(result.getDescription())) {
                    descriptions.add(result.getDescription().trim());
                }
                String riskLevel = result.getRiskLevel();
                if (!StringUtils.hasText(riskLevel)) {
                    continue;
                }
                if ("high".equalsIgnoreCase(riskLevel)) {
                    hasReject = true;
                } else if ("medium".equalsIgnoreCase(riskLevel)) {
                    hasReview = true;
                }
            }
            String reason = buildReason(descriptions, labels, body.getData().getRiskLevel());
            if (hasReject) {
                return ImageModerationResult.reject(defaultReason(reason, "图片未通过审核"), labels);
            }
            if (hasReview || "medium".equalsIgnoreCase(body.getData().getRiskLevel())) {
                return ImageModerationResult.review(defaultReason(reason, "图片需人工审核"), labels);
            }
            return ImageModerationResult.pass();
        } catch (Exception exception) {
            return fallbackOnError("图片审核调用失败: " + exception.getMessage());
        }
    }

    private Client buildClient() throws Exception {
        Config config = new Config();
        config.setAccessKeyId(resolveAccessKeyId());
        config.setAccessKeySecret(resolveAccessKeySecret());
        config.setEndpoint(resolveEndpoint());
        config.setReadTimeout(properties.getReadTimeoutMillis());
        config.setConnectTimeout(properties.getReadTimeoutMillis());
        return new Client(config);
    }

    private ImageModerationRequest buildRequest(String bucketName, String objectKey, String regionId) {
        ImageModerationRequest request = new ImageModerationRequest();
        request.setService(properties.getService());
        request.setServiceParameters(buildServiceParameters(bucketName, objectKey, regionId));
        return request;
    }

    /**
     * 图片审核走 OSS 授权方式，避免要求临时图必须公网可访问。
     */
    private String buildServiceParameters(String bucketName, String objectKey, String regionId) {
        try {
            return objectMapper.writeValueAsString(Map.of(
                    "ossBucketName", bucketName,
                    "ossObjectName", objectKey,
                    "ossRegionId", regionId
            ));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("构建图片审核请求失败", exception);
        }
    }

    private ImageModerationResult fallbackOnError(String reason) {
        log.warn("Aliyun image moderation fallback: service={}, reason={}", properties.getService(), reason);
        if (properties.isFallbackToReviewOnError()) {
            return ImageModerationResult.review(reason, List.of());
        }
        return ImageModerationResult.pass();
    }

    private String buildReason(List<String> descriptions, List<String> labels, String riskLevel) {
        List<String> reasons = new ArrayList<>();
        if (StringUtils.hasText(riskLevel) && !"low".equalsIgnoreCase(riskLevel)) {
            reasons.add("风险等级: " + riskLevel);
        }
        if (!descriptions.isEmpty()) {
            reasons.add(String.join("；", new LinkedHashSet<>(descriptions)));
        }
        if (!labels.isEmpty()) {
            reasons.add("命中标签: " + String.join("、", new LinkedHashSet<>(labels)));
        }
        return reasons.isEmpty() ? null : String.join("；", reasons);
    }

    private String defaultReason(String reason, String defaultReason) {
        return StringUtils.hasText(reason) ? reason : defaultReason;
    }

    private String safeMessage(String message) {
        return StringUtils.hasText(message) ? message.trim() : "empty";
    }

    /**
     * 图片审核优先读专属配置；若未单独配置，则回退复用文本审核或 OSS 已配置的阿里云凭证。
     * 这样线上只维护一套 AccessKey 也能正常启用图片审核。
     */
    private String resolveAccessKeyId() {
        if (StringUtils.hasText(properties.getAccessKeyId())) {
            return properties.getAccessKeyId().trim();
        }
        if (StringUtils.hasText(textModerationProperties.getAccessKeyId())) {
            return textModerationProperties.getAccessKeyId().trim();
        }
        if (StringUtils.hasText(ossProperties.getAccessKeyId())) {
            return ossProperties.getAccessKeyId().trim();
        }
        return null;
    }

    private String resolveAccessKeySecret() {
        if (StringUtils.hasText(properties.getAccessKeySecret())) {
            return properties.getAccessKeySecret().trim();
        }
        if (StringUtils.hasText(textModerationProperties.getAccessKeySecret())) {
            return textModerationProperties.getAccessKeySecret().trim();
        }
        if (StringUtils.hasText(ossProperties.getAccessKeySecret())) {
            return ossProperties.getAccessKeySecret().trim();
        }
        return null;
    }

    private String resolveEndpoint() {
        if (StringUtils.hasText(properties.getEndpoint())) {
            return properties.getEndpoint().trim();
        }
        if (StringUtils.hasText(textModerationProperties.getEndpoint())) {
            return textModerationProperties.getEndpoint().trim();
        }
        return null;
    }
}
