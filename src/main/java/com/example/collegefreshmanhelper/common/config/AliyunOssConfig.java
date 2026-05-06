package com.example.collegefreshmanhelper.common.config;

import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import org.springframework.util.StringUtils;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

@Configuration
@EnableConfigurationProperties(AliyunOssProperties.class)
public class AliyunOssConfig {

    @Bean(destroyMethod = "shutdown")
    @ConditionalOnProperty(prefix = "storage.aliyun.oss", name = "enabled", havingValue = "true")
    public OSS ossClient(AliyunOssProperties properties) {
        List<String> missingFields = new ArrayList<>();
        if (!StringUtils.hasText(properties.getEndpoint())) {
            missingFields.add("storage.aliyun.oss.endpoint");
        }
        if (!StringUtils.hasText(properties.getAccessKeyId())) {
            missingFields.add("storage.aliyun.oss.access-key-id");
        }
        if (!StringUtils.hasText(properties.getAccessKeySecret())) {
            missingFields.add("storage.aliyun.oss.access-key-secret");
        }
        if (!StringUtils.hasText(properties.getBucketName())) {
            missingFields.add("storage.aliyun.oss.bucket-name");
        }
        if (!missingFields.isEmpty()) {
            throw new IllegalStateException("OSS 已启用，但缺少配置项: " + String.join(", ", missingFields));
        }
        return new OSSClientBuilder().build(
                properties.getEndpoint(),
                properties.getAccessKeyId(),
                properties.getAccessKeySecret()
        );
    }
}
