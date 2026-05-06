package com.example.collegefreshmanhelper.admin.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AdminGrantTitleRequest {

    @NotBlank(message = "邮箱不能为空")
    @Email(message = "邮箱格式不正确")
    @Size(max = 128, message = "邮箱长度不能超过128位")
    private String email;

    @NotNull(message = "头衔ID不能为空")
    private Long titleId;

    private Boolean wearing;

    @Size(max = 255, message = "发放备注长度不能超过255")
    private String remark;

    private LocalDateTime expiredAt;
}
