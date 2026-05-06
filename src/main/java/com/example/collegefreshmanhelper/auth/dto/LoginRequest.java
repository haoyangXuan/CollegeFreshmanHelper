package com.example.collegefreshmanhelper.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class LoginRequest {

    @NotBlank(message = "请输入邮箱")
    @Email(message = "邮箱格式不正确")
    private String email;

    /**
     * 兼容旧版本客户端保留的账号字段。
     * 现阶段登录优先使用 email；如果 email 为空，再回退到 username。
     */
    private String username;

    @NotBlank(message = "请输入密码")
    @Size(min = 8, max = 32, message = "长度需为8到32位")
    private String password;
}
