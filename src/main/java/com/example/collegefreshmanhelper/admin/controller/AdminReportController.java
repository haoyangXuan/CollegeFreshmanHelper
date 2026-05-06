package com.example.collegefreshmanhelper.admin.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import com.example.collegefreshmanhelper.admin.vo.AdminReportVO;
import com.example.collegefreshmanhelper.common.model.ApiResponse;
import com.example.collegefreshmanhelper.common.model.PageResult;
import com.example.collegefreshmanhelper.common.util.LoginUserContext;
import com.example.collegefreshmanhelper.report.dto.AdminReportDismissRequest;
import com.example.collegefreshmanhelper.report.dto.AdminReportResolveRequest;
import com.example.collegefreshmanhelper.report.entity.ContentReport;
import com.example.collegefreshmanhelper.report.service.AdminReportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台举报治理接口。
 */
@RestController
@RequiredArgsConstructor
@SaCheckRole("admin")
@RequestMapping("/api/admin/reports")
public class AdminReportController {

    private final AdminReportService adminReportService;

    @GetMapping("/page")
    public ApiResponse<PageResult<AdminReportVO>> pageReports(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Integer targetType,
            @RequestParam(required = false) Integer reasonType) {
        return ApiResponse.success(adminReportService.pageReports(pageNum, pageSize, keyword, status, targetType, reasonType));
    }

    @PostMapping("/{reportId}/resolve")
    public ApiResponse<ContentReport> resolveReport(
            @PathVariable Long reportId,
            @Valid @RequestBody AdminReportResolveRequest request) {
        return ApiResponse.success(adminReportService.resolveReport(
                LoginUserContext.getCurrentUserId(), reportId, request.getAction(), request.getRemark()
        ));
    }

    @PostMapping("/{reportId}/dismiss")
    public ApiResponse<ContentReport> dismissReport(
            @PathVariable Long reportId,
            @Valid @RequestBody AdminReportDismissRequest request) {
        return ApiResponse.success(adminReportService.dismissReport(
                LoginUserContext.getCurrentUserId(), reportId, request.getRemark()
        ));
    }
}
