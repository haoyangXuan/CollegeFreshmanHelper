package com.example.collegefreshmanhelper.admin.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 审核驳回原因请求。
 */
@Data
public class AdminAuditReasonRequest {

    @NotBlank
    private String reason;
}
