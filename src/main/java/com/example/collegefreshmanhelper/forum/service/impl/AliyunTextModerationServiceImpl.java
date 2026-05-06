package com.example.collegefreshmanhelper.forum.service.impl;

import com.aliyun.green20220302.Client;
import com.aliyun.green20220302.models.TextModerationRequest;
import com.aliyun.green20220302.models.TextModerationResponse;
import com.aliyun.green20220302.models.TextModerationResponseBody;
import com.aliyun.teaopenapi.models.Config;
import com.example.collegefreshmanhelper.forum.config.AliyunTextModerationProperties;
import com.example.collegefreshmanhelper.forum.service.TextModerationService;
import com.example.collegefreshmanhelper.forum.vo.TextModerationResult;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 阿里云文本审核服务实现。
 *
 * <p>当前接入的是阿里云内容安全 TextModeration 接口，
 * 仅用于论坛发帖文本审核。
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class AliyunTextModerationServiceImpl implements TextModerationService {

    private final AliyunTextModerationProperties properties;
    private final ObjectMapper objectMapper;

    /**
     * 根据配置判断文本审核能力是否可用。
     */
    @Override
    public boolean isAvailable() {
        return properties.isEnabled()
                && StringUtils.hasText(properties.getAccessKeyId())
                && StringUtils.hasText(properties.getAccessKeySecret())
                && StringUtils.hasText(properties.getEndpoint());
    }

    /**
     * 审核帖子标题与正文。
     *
     * <p>实现策略：
     * 1. 未启用审核时，直接放行，避免影响本地开发联调。
     * 2. 审核服务可用时，将标题与正文拼成同一段文本统一送审。
     * 3. 调用异常时，按配置决定是降级为人工审核，还是直接放行。
     */
    @Override
    public TextModerationResult moderatePost(String title, String content) {
        if (!isAvailable()) {
            return TextModerationResult.pass();
        }

        try {
            TextModerationResponse response = buildClient().textModeration(buildRequest(title, content));
            TextModerationResponseBody body = response.getBody();
            if (body == null) {
                return fallbackOnError("文本审核失败: response body 为空");
            }
            if (body.getCode() == null) {
                return fallbackOnError("文本审核失败: 返回 code 为空");
            }
            if (body.getCode() != 200) {
                return fallbackOnError("文本审核失败: code=" + body.getCode() + ", message=" + safeMessage(body.getMessage()));
            }
            if (body.getData() == null) {
                return fallbackOnError("文本审核失败: data 为空, message=" + safeMessage(body.getMessage()));
            }

            List<String> labels = extractLabels(body);
            String reason = buildReason(body, labels);
            if (labels.isEmpty() && !StringUtils.hasText(reason)) {
                return TextModerationResult.pass();
            }

            /*
             * 当前论坛只做纯文本发帖，审核策略直接收紧：
             * 1. 只要阿里云明确返回了风险标签或原因，就视为“内容违规”，直接驳回。
             * 2. 仅当审核服务本身调用失败、返回异常或无法判定时，才降级为人工审核。
             *
             * 这样可以保证用户在发布明显违规内容时，前端立即得到“未通过审核”的结果，
             * 而不是被笼统地放进“审核中”。
             */
            return TextModerationResult.reject(defaultReason(reason, "帖子内容未通过文本审核"), labels);
        } catch (Exception exception) {
            return fallbackOnError("文本审核调用失败: " + exception.getMessage());
        }
    }

    /**
     * 构造阿里云内容安全客户端。
     */
    private Client buildClient() throws Exception {
        Config config = new Config();
        config.setAccessKeyId(properties.getAccessKeyId());
        config.setAccessKeySecret(properties.getAccessKeySecret());
        config.setEndpoint(properties.getEndpoint());
        config.setReadTimeout(properties.getReadTimeoutMillis());
        config.setConnectTimeout(properties.getReadTimeoutMillis());
        return new Client(config);
    }

    /**
     * 组装文本审核请求。
     */
    private TextModerationRequest buildRequest(String title, String content) {
        TextModerationRequest request = new TextModerationRequest();
        request.setService(properties.getService());
        request.setServiceParameters(buildServiceParameters(title, content));
        return request;
    }

    /**
     * 将标题与正文拼成一段更利于审核判断的文本，并按阿里要求编码成 JSON 字符串。
     */
    private String buildServiceParameters(String title, String content) {
        try {
            return objectMapper.writeValueAsString(Map.of("content", buildModerationText(title, content)));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("构建文本审核请求失败", exception);
        }
    }

    private String buildModerationText(String title, String content) {
        StringBuilder builder = new StringBuilder();
        if (StringUtils.hasText(title)) {
            builder.append("标题：").append(title.trim());
        }
        if (StringUtils.hasText(content)) {
            if (!builder.isEmpty()) {
                builder.append('\n');
            }
            builder.append("正文：").append(content.trim());
        }
        return builder.toString();
    }

    /**
     * 从阿里云返回结果中提取命中的标签。
     */
    private List<String> extractLabels(TextModerationResponseBody body) {
        List<String> labels = new ArrayList<>();
        String rawLabels = body.getData().getLabels();
        if (!StringUtils.hasText(rawLabels)) {
            return labels;
        }
        for (String label : rawLabels.split(",")) {
            if (StringUtils.hasText(label)) {
                labels.add(label.trim().toLowerCase(Locale.ROOT));
            }
        }
        return labels;
    }

    /**
     * 优先使用返回中的审核说明，若无则退化到标签拼接。
     */
    private String buildReason(TextModerationResponseBody body, List<String> labels) {
        if (StringUtils.hasText(body.getData().getReason())) {
            return body.getData().getReason().trim();
        }
        if (!labels.isEmpty()) {
            return "命中标签: " + String.join("、", labels);
        }
        return null;
    }

    /**
     * 审核异常时的统一降级策略。
     */
    private TextModerationResult fallbackOnError(String reason) {
        log.warn("Aliyun text moderation fallback: service={}, reason={}", properties.getService(), reason);
        if (properties.isFallbackToReviewOnError()) {
            return TextModerationResult.review(reason, List.of());
        }
        return TextModerationResult.pass();
    }

    private String defaultReason(String reason, String defaultReason) {
        return StringUtils.hasText(reason) ? reason : defaultReason;
    }

    private String safeMessage(String message) {
        return StringUtils.hasText(message) ? message.trim() : "empty";
    }
}
