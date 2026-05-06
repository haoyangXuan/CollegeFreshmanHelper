package com.example.collegefreshmanhelper.forum.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 论坛审核配置注册。
 */
@Configuration
@EnableConfigurationProperties({AliyunTextModerationProperties.class, AliyunImageModerationProperties.class})
public class ForumModerationConfig {
}
