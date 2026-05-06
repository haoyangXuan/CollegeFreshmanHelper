package com.example.collegefreshmanhelper.report.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 用户提交举报时的请求体。
 */
@Data
public class ContentReportCreateRequest {

    @NotNull
    @Min(value = 2, message = "举报目标类型不合法")
    @Max(value = 3, message = "举报目标类型不合法")
    private Integer targetType;

    @NotNull
    private Long targetId;

    @NotNull
    @Min(value = 1, message = "举报原因类型不合法")
    @Max(value = 6, message = "举报原因类型不合法")
    private Integer reasonType;

    @Size(max = 255, message = "举报补充说明不能超过 255 个字符")
    private String reasonDetail;
}
