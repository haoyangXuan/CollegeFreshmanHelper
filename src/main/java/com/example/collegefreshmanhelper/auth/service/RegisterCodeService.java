package com.example.collegefreshmanhelper.auth.service;

public interface RegisterCodeService {

    /**
     * 生成并发送注册验证码。
     */
    void sendCode(String email, String clientIp);

    /**
     * 校验邮箱与验证码是否匹配。
     */
    void verifyCode(String email, String code);

    /**
     * 注册成功后清理验证码，避免重复使用。
     */
    void clearCode(String email);
}
