package com.example.collegefreshmanhelper.auth.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(RegisterCodeProperties.class)
public class AuthConfig {
}
