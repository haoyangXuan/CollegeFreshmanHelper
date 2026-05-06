package com.example.collegefreshmanhelper.report.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 管理员处理举报并对内容采取动作时的请求体。
 */
@Data
public class AdminReportResolveRequest {

    @NotNull
    @Min(value = 1, message = "处理动作不合法")
    @Max(value = 2, message = "处理动作不合法")
    private Integer action;

    @NotBlank
    @Size(max = 255, message = "处理备注不能超过 255 个字符")
    private String remark;
}
