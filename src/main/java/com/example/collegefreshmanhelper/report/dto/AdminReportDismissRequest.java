package com.example.collegefreshmanhelper.report.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 管理员驳回举报时的请求体。
 */
@Data
public class AdminReportDismissRequest {

    @NotBlank
    @Size(max = 255, message = "驳回备注不能超过 255 个字符")
    private String remark;
}
