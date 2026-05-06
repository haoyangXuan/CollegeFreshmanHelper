package com.example.collegefreshmanhelper.report.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.collegefreshmanhelper.report.dto.ContentReportCreateRequest;
import com.example.collegefreshmanhelper.report.entity.ContentReport;

/**
 * 举报服务。
 */
public interface ContentReportService extends IService<ContentReport> {

    /**
     * 创建一条新的举报单。
     *
     * <p>同一用户在同一目标仍有待处理举报时，不允许重复提交，
     * 避免管理员后台被相同举报刷屏。
     */
    ContentReport createReport(Long reporterUserId, ContentReportCreateRequest request);
}
