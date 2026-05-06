package com.example.collegefreshmanhelper.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RegisterRequest {

    @NotBlank(message = "请输入邮箱")
    @Email(message = "邮箱格式不正确")
    @Size(max = 128, message = "邮箱长度不能超过128位")
    private String email;

    @NotBlank(message = "请输入邮箱验证码")
    @Size(min = 6, max = 6, message = "邮箱验证码需为6位")
    private String emailCode;

    @NotBlank(message = "请输入密码")
    @Size(min = 8, max = 32, message = "长度需为8到32位")
    private String password;

    @NotBlank(message = "请输入昵称")
    @Size(max = 32, message = "长度不能超过32位")
    private String nickname;

    @NotNull(message = "请选择身份")
    private Integer role;

    @Min(value = 2000, message = "入学年份需在2000到2100之间")
    @Max(value = 2100, message = "入学年份需在2000到2100之间")
    private Integer admissionYear;
}
