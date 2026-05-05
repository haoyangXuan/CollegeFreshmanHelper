package com.example.collegefreshmanhelper.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 管理员驳回候选问题时填写的原因。
 */
@Data
public class AdminKnowledgeCandidateRejectRequest {

    @NotBlank(message = "驳回原因不能为空")
    @Size(max = 255, message = "驳回原因不能超过255个字符")
    private String reason;
}
