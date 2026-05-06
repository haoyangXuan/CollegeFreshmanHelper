package com.example.collegefreshmanhelper.report.service;

import com.example.collegefreshmanhelper.admin.vo.AdminReportVO;
import com.example.collegefreshmanhelper.common.model.PageResult;
import com.example.collegefreshmanhelper.report.entity.ContentReport;

/**
 * 后台举报治理服务。
 */
public interface AdminReportService {

    /**
     * 分页查看举报单列表。
     */
    PageResult<AdminReportVO> pageReports(long pageNum, long pageSize, String keyword, Integer status, Integer targetType, Integer reasonType);

    /**
     * 采纳举报并对目标内容执行隐藏或删除动作。
     */
    ContentReport resolveReport(Long adminUserId, Long reportId, Integer action, String remark);

    /**
     * 驳回举报，但不对目标内容做任何治理动作。
     */
    ContentReport dismissReport(Long adminUserId, Long reportId, String remark);
}
