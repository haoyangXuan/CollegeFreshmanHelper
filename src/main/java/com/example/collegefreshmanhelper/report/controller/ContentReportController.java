package com.example.collegefreshmanhelper.report.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import com.example.collegefreshmanhelper.common.annotation.RateLimit;
import com.example.collegefreshmanhelper.common.enums.RateLimitTarget;
import com.example.collegefreshmanhelper.common.model.ApiResponse;
import com.example.collegefreshmanhelper.common.util.LoginUserContext;
import com.example.collegefreshmanhelper.report.dto.ContentReportCreateRequest;
import com.example.collegefreshmanhelper.report.entity.ContentReport;
import com.example.collegefreshmanhelper.report.service.ContentReportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 前台举报接口。
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/reports")
public class ContentReportController {

    private final ContentReportService contentReportService;

    /**
     * 用户提交举报。
     *
     * <p>举报接口必须登录后才能访问，同时额外挂用户级频控，
     * 避免恶意批量举报造成后台治理噪音。
     */
    @SaCheckLogin
    @RateLimit(key = "forum:report:create", windowSeconds = 600, maxRequests = 10, target = RateLimitTarget.USER, message = "举报过于频繁，请稍后再试")
    @PostMapping
    public ApiResponse<ContentReport> createReport(@Valid @RequestBody ContentReportCreateRequest request) {
        return ApiResponse.success(contentReportService.createReport(LoginUserContext.getCurrentUserId(), request));
    }
}
