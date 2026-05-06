package com.example.collegefreshmanhelper.report.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.collegefreshmanhelper.admin.service.AdminContentService;
import com.example.collegefreshmanhelper.admin.service.AdminOperationLogService;
import com.example.collegefreshmanhelper.admin.vo.AdminReportVO;
import com.example.collegefreshmanhelper.common.exception.BusinessException;
import com.example.collegefreshmanhelper.common.model.PageResult;
import com.example.collegefreshmanhelper.forum.entity.ForumPost;
import com.example.collegefreshmanhelper.forum.entity.ForumReply;
import com.example.collegefreshmanhelper.forum.service.ForumPostService;
import com.example.collegefreshmanhelper.forum.service.ForumReplyService;
import com.example.collegefreshmanhelper.report.entity.ContentReport;
import com.example.collegefreshmanhelper.report.mapper.ContentReportMapper;
import com.example.collegefreshmanhelper.report.service.AdminReportService;
import com.example.collegefreshmanhelper.user.entity.SysUser;
import com.example.collegefreshmanhelper.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 后台举报治理服务实现。
 */
@Service
@RequiredArgsConstructor
public class AdminReportServiceImpl extends ServiceImpl<ContentReportMapper, ContentReport> implements AdminReportService {

    private static final int TARGET_TYPE_POST = 2;
    private static final int TARGET_TYPE_REPLY = 3;
    private static final int TARGET_TYPE_REPORT = 5;

    private static final int STATUS_PENDING = 0;
    private static final int STATUS_RESOLVED = 1;
    private static final int STATUS_DISMISSED = 2;

    private static final int HANDLE_ACTION_HIDE = 1;
    private static final int HANDLE_ACTION_DELETE = 2;
    private static final int HANDLE_ACTION_IGNORE = 3;

    private final UserService userService;
    private final ForumPostService forumPostService;
    private final ForumReplyService forumReplyService;
    private final AdminContentService adminContentService;
    private final AdminOperationLogService adminOperationLogService;

    /**
     * 后台分页查询举报单。
     *
     * <p>列表默认按“待处理优先、创建时间倒序”排列，
     * 让管理员优先看到仍然堵在治理队列中的内容。
     */
    @Override
    public PageResult<AdminReportVO> pageReports(long pageNum, long pageSize, String keyword, Integer status, Integer targetType, Integer reasonType) {
        Page<ContentReport> page = new Page<>(pageNum, pageSize);
        var query = lambdaQuery().eq(ContentReport::getDeleted, 0);
        if (status != null) {
            query.eq(ContentReport::getStatus, status);
        }
        if (targetType != null) {
            query.eq(ContentReport::getTargetType, targetType);
        }
        if (reasonType != null) {
            query.eq(ContentReport::getReasonType, reasonType);
        }
        if (StringUtils.hasText(keyword)) {
            String trimmedKeyword = keyword.trim();
            Set<Long> matchedUserIds = searchUserIds(trimmedKeyword);
            query.and(wrapper -> {
                wrapper.like(ContentReport::getTargetTitleSnapshot, trimmedKeyword)
                        .or()
                        .like(ContentReport::getTargetContentSnapshot, trimmedKeyword)
                        .or()
                        .like(ContentReport::getReasonDetail, trimmedKeyword)
                        .or()
                        .like(ContentReport::getHandleRemark, trimmedKeyword);
                if (!matchedUserIds.isEmpty()) {
                    wrapper.or()
                            .in(ContentReport::getReporterUserId, matchedUserIds)
                            .or()
                            .in(ContentReport::getTargetUserId, matchedUserIds)
                            .or()
                            .in(ContentReport::getHandlerAdminId, matchedUserIds);
                }
            });
        }
        query.orderByAsc(ContentReport::getStatus)
                .orderByDesc(ContentReport::getCreatedAt)
                .page(page);

        Map<Long, SysUser> userMap = loadUserMap(page.getRecords());
        Map<Long, ForumPost> postMap = loadPostMap(page.getRecords());
        Map<Long, ForumReply> replyMap = loadReplyMap(page.getRecords());

        Page<AdminReportVO> resultPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        resultPage.setRecords(page.getRecords().stream()
                .map(report -> toAdminReportVO(report, userMap, postMap, replyMap))
                .toList());
        return PageResult.of(resultPage);
    }

    /**
     * 采纳举报并同步治理目标内容。
     *
     * <p>一旦管理员确认该内容违规，会将同一目标下仍处于待处理状态的举报一并关闭，
     * 避免多个举报单重复占据后台待办列表。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ContentReport resolveReport(Long adminUserId, Long reportId, Integer action, String remark) {
        ContentReport report = getPendingReport(reportId);
        ContentReport before = copyReport(report);
        String normalizedRemark = normalizeRequiredRemark(remark);

        if (HANDLE_ACTION_HIDE == action) {
            applyHideAction(adminUserId, report, normalizedRemark);
        } else if (HANDLE_ACTION_DELETE == action) {
            applyDeleteAction(adminUserId, report, normalizedRemark);
        } else {
            throw new BusinessException("处理动作不合法");
        }

        closePendingReportsForTarget(adminUserId, report, STATUS_RESOLVED, action, normalizedRemark);
        ContentReport after = getById(reportId);
        adminOperationLogService.record(
                adminUserId,
                TARGET_TYPE_REPORT,
                reportId,
                HANDLE_ACTION_HIDE == action ? "RESOLVE_REPORT_HIDE" : "RESOLVE_REPORT_DELETE",
                before,
                after,
                normalizedRemark
        );
        return after;
    }

    /**
     * 驳回举报，但保留举报记录和处理备注。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ContentReport dismissReport(Long adminUserId, Long reportId, String remark) {
        ContentReport report = getPendingReport(reportId);
        ContentReport before = copyReport(report);
        String normalizedRemark = normalizeRequiredRemark(remark);

        closePendingReportsForTarget(adminUserId, report, STATUS_DISMISSED, HANDLE_ACTION_IGNORE, normalizedRemark);
        ContentReport after = getById(reportId);
        adminOperationLogService.record(adminUserId, TARGET_TYPE_REPORT, reportId, "DISMISS_REPORT", before, after, normalizedRemark);
        return after;
    }

    /**
     * 根据举报目标执行隐藏操作。
     */
    private void applyHideAction(Long adminUserId, ContentReport report, String remark) {
        if (TARGET_TYPE_POST == report.getTargetType()) {
            adminContentService.updatePostVisibility(adminUserId, report.getTargetId(), false, remark);
            return;
        }
        if (TARGET_TYPE_REPLY == report.getTargetType()) {
            adminContentService.updateReplyVisibility(adminUserId, report.getTargetId(), false, remark);
            return;
        }
        throw new BusinessException("举报目标类型不合法");
    }

    /**
     * 根据举报目标执行删除操作。
     */
    private void applyDeleteAction(Long adminUserId, ContentReport report, String remark) {
        if (TARGET_TYPE_POST == report.getTargetType()) {
            adminContentService.deletePost(adminUserId, report.getTargetId(), remark);
            return;
        }
        if (TARGET_TYPE_REPLY == report.getTargetType()) {
            adminContentService.deleteReply(adminUserId, report.getTargetId(), remark);
            return;
        }
        throw new BusinessException("举报目标类型不合法");
    }

    /**
     * 将同一目标下所有待处理举报一次性关闭。
     *
     * <p>这样管理员只需要处理一次动作，后台不会残留同一违规内容的重复待办。
     */
    private void closePendingReportsForTarget(Long adminUserId, ContentReport report, Integer status, Integer handleAction, String handleRemark) {
        lambdaUpdate()
                .eq(ContentReport::getTargetType, report.getTargetType())
                .eq(ContentReport::getTargetId, report.getTargetId())
                .eq(ContentReport::getStatus, STATUS_PENDING)
                .eq(ContentReport::getDeleted, 0)
                .set(ContentReport::getStatus, status)
                .set(ContentReport::getHandleAction, handleAction)
                .set(ContentReport::getHandlerAdminId, adminUserId)
                .set(ContentReport::getHandleRemark, handleRemark)
                .set(ContentReport::getHandledAt, LocalDateTime.now())
                .update();
    }

    /**
     * 仅允许处理仍处于待处理状态的举报单。
     */
    private ContentReport getPendingReport(Long reportId) {
        ContentReport report = getById(reportId);
        if (report == null || Integer.valueOf(1).equals(report.getDeleted())) {
            throw new BusinessException("举报单不存在");
        }
        if (!Integer.valueOf(STATUS_PENDING).equals(report.getStatus())) {
            throw new BusinessException("该举报单已处理，请刷新后重试");
        }
        return report;
    }

    /**
     * 构建后台举报列表展示对象。
     */
    private AdminReportVO toAdminReportVO(
            ContentReport report,
            Map<Long, SysUser> userMap,
            Map<Long, ForumPost> postMap,
            Map<Long, ForumReply> replyMap) {
        AdminReportVO vo = new AdminReportVO();
        vo.setId(report.getId());
        vo.setReporterUserId(report.getReporterUserId());
        vo.setReporterNickname(resolveUserNickname(userMap.get(report.getReporterUserId()), report.getReporterUserId()));
        vo.setTargetType(report.getTargetType());
        vo.setTargetId(report.getTargetId());
        vo.setTargetPostId(report.getTargetPostId());
        vo.setTargetUserId(report.getTargetUserId());
        vo.setTargetUserNickname(resolveUserNickname(userMap.get(report.getTargetUserId()), report.getTargetUserId()));
        vo.setTargetTitleSnapshot(report.getTargetTitleSnapshot());
        vo.setTargetContentSnapshot(report.getTargetContentSnapshot());
        vo.setReasonType(report.getReasonType());
        vo.setReasonDetail(report.getReasonDetail());
        vo.setStatus(report.getStatus());
        vo.setHandleAction(report.getHandleAction());
        vo.setHandlerAdminId(report.getHandlerAdminId());
        vo.setHandlerAdminNickname(resolveUserNickname(userMap.get(report.getHandlerAdminId()), report.getHandlerAdminId()));
        vo.setHandleRemark(report.getHandleRemark());
        vo.setHandledAt(report.getHandledAt());
        vo.setCreatedAt(report.getCreatedAt());

        if (TARGET_TYPE_POST == report.getTargetType()) {
            ForumPost post = postMap.get(report.getTargetId());
            if (post != null) {
                vo.setTargetStatus(post.getStatus());
                vo.setTargetVisibility(post.getVisibility());
                vo.setTargetDeleted(post.getDeleted());
            }
        } else if (TARGET_TYPE_REPLY == report.getTargetType()) {
            ForumReply reply = replyMap.get(report.getTargetId());
            if (reply != null) {
                vo.setTargetStatus(reply.getStatus());
                vo.setTargetVisibility(reply.getVisibility());
                vo.setTargetDeleted(reply.getDeleted());
            }
        }
        return vo;
    }

    /**
     * 批量加载举报列表里涉及的用户。
     */
    private Map<Long, SysUser> loadUserMap(List<ContentReport> reports) {
        Set<Long> userIds = reports.stream()
                .flatMap(report -> java.util.stream.Stream.of(report.getReporterUserId(), report.getTargetUserId(), report.getHandlerAdminId()))
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet());
        if (userIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return userService.listByIds(userIds).stream()
                .collect(Collectors.toMap(SysUser::getId, Function.identity()));
    }

    /**
     * 批量加载帖子目标当前状态。
     */
    private Map<Long, ForumPost> loadPostMap(List<ContentReport> reports) {
        Set<Long> postIds = reports.stream()
                .filter(report -> TARGET_TYPE_POST == report.getTargetType())
                .map(ContentReport::getTargetId)
                .collect(Collectors.toSet());
        if (postIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return forumPostService.listByIds(postIds).stream()
                .collect(Collectors.toMap(ForumPost::getId, Function.identity()));
    }

    /**
     * 批量加载评论目标当前状态。
     */
    private Map<Long, ForumReply> loadReplyMap(List<ContentReport> reports) {
        Set<Long> replyIds = reports.stream()
                .filter(report -> TARGET_TYPE_REPLY == report.getTargetType())
                .map(ContentReport::getTargetId)
                .collect(Collectors.toSet());
        if (replyIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return forumReplyService.listByIds(replyIds).stream()
                .collect(Collectors.toMap(ForumReply::getId, Function.identity()));
    }

    /**
     * 关键字模糊匹配用户昵称、用户名。
     */
    private Set<Long> searchUserIds(String keyword) {
        List<SysUser> users = userService.lambdaQuery()
                .eq(SysUser::getDeleted, 0)
                .and(wrapper -> wrapper.like(SysUser::getNickname, keyword).or().like(SysUser::getUsername, keyword))
                .list();
        if (users.isEmpty()) {
            return Collections.emptySet();
        }
        return users.stream().map(SysUser::getId).collect(Collectors.toSet());
    }

    /**
     * 用户昵称缺失时，统一回退为带 ID 的兜底文案。
     */
    private String resolveUserNickname(SysUser user, Long userId) {
        if (user == null) {
            return userId == null ? null : "用户#" + userId;
        }
        return user.getNickname();
    }

    /**
     * 处理备注为必填字段，统一做空白裁剪。
     */
    private String normalizeRequiredRemark(String value) {
        if (!StringUtils.hasText(value)) {
            throw new BusinessException("请填写处理备注");
        }
        return value.trim();
    }

    /**
     * 拷贝举报单，用于后台操作日志 beforeData。
     */
    private ContentReport copyReport(ContentReport report) {
        ContentReport copy = new ContentReport();
        BeanUtils.copyProperties(report, copy);
        return copy;
    }
}
