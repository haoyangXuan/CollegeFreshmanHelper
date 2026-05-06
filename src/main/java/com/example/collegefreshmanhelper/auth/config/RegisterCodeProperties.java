package com.example.collegefreshmanhelper.auth.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "auth.register-code")
public class RegisterCodeProperties {

    private String subject = "河北工程大学新生入学帮助系统邮箱验证码（个人学习使用，非官方）";
    private int expireMinutes = 10;
    private int resendCooldownSeconds = 60;
    private int emailDailyLimit = 10;
    private int ipHourlyLimit = 30;
    private int blockHours = 24;
    private String fromAddress;
}
