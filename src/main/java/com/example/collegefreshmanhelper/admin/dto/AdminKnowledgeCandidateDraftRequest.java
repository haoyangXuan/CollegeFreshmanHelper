package com.example.collegefreshmanhelper.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 管理员保存候选知识草稿时提交的内容。
 */
@Data
public class AdminKnowledgeCandidateDraftRequest {

    @NotBlank(message = "问题不能为空")
    @Size(max = 1000, message = "问题长度不能超过1000个字符")
    private String questionText;

    @NotBlank(message = "答案不能为空")
    private String answerText;

    @Size(max = 64, message = "分类长度不能超过64个字符")
    private String category;

    private String contextText;
}
