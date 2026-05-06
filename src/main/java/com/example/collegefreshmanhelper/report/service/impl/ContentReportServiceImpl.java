package com.example.collegefreshmanhelper.report.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.collegefreshmanhelper.common.exception.BusinessException;
import com.example.collegefreshmanhelper.forum.entity.ForumPost;
import com.example.collegefreshmanhelper.forum.entity.ForumReply;
import com.example.collegefreshmanhelper.forum.service.ForumPostService;
import com.example.collegefreshmanhelper.forum.service.ForumReplyService;
import com.example.collegefreshmanhelper.report.dto.ContentReportCreateRequest;
import com.example.collegefreshmanhelper.report.entity.ContentReport;
import com.example.collegefreshmanhelper.report.mapper.ContentReportMapper;
import com.example.collegefreshmanhelper.report.service.ContentReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 举报服务实现。
 */
@Service
@RequiredArgsConstructor
public class ContentReportServiceImpl extends ServiceImpl<ContentReportMapper, ContentReport> implements ContentReportService {

    private static final int TARGET_TYPE_POST = 2;
    private static final int TARGET_TYPE_REPLY = 3;
    private static final int STATUS_PENDING = 0;
    private static final int HANDLE_ACTION_NONE = 0;
    private static final int MAX_SNAPSHOT_LENGTH = 500;

    private final ForumPostService forumPostService;
    private final ForumReplyService forumReplyService;

    /**
     * 创建举报单并固化内容快照。
     *
     * <p>举报创建时只允许指向当前仍然处于“已发布且可见”的内容，
     * 这样后台治理面对的始终是线上真实可见内容，而不是已经下线或待审数据。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ContentReport createReport(Long reporterUserId, ContentReportCreateRequest request) {
        validateDuplicatePendingReport(reporterUserId, request.getTargetType(), request.getTargetId());

        ContentReport report = new ContentReport();
        report.setReporterUserId(reporterUserId);
        report.setTargetType(request.getTargetType());
        report.setTargetId(request.getTargetId());
        report.setReasonType(request.getReasonType());
        report.setReasonDetail(normalizeOptionalText(request.getReasonDetail()));
        report.setStatus(STATUS_PENDING);
        report.setHandleAction(HANDLE_ACTION_NONE);

        if (TARGET_TYPE_POST == request.getTargetType()) {
            fillPostReportSnapshot(reporterUserId, request.getTargetId(), report);
        } else if (TARGET_TYPE_REPLY == request.getTargetType()) {
            fillReplyReportSnapshot(reporterUserId, request.getTargetId(), report);
        } else {
            throw new BusinessException("举报目标类型不合法");
        }

        save(report);
        return report;
    }

    /**
     * 构建帖子举报快照。
     */
    private void fillPostReportSnapshot(Long reporterUserId, Long postId, ContentReport report) {
        ForumPost post = forumPostService.getById(postId);
        if (post == null || Integer.valueOf(1).equals(post.getDeleted())) {
            throw new BusinessException("帖子不存在");
        }
        if (!isPublishedAndVisible(post.getStatus(), post.getVisibility())) {
            throw new BusinessException("当前帖子不可举报");
        }
        if (reporterUserId.equals(post.getUserId())) {
            throw new BusinessException("不能举报自己的帖子");
        }

        report.setTargetPostId(post.getId());
        report.setTargetUserId(post.getUserId());
        report.setTargetTitleSnapshot(post.getTitle());
        report.setTargetContentSnapshot(buildContentSnapshot(post.getContent()));
    }

    /**
     * 构建评论举报快照。
     */
    private void fillReplyReportSnapshot(Long reporterUserId, Long replyId, ContentReport report) {
        ForumReply reply = forumReplyService.getById(replyId);
        if (reply == null || Integer.valueOf(1).equals(reply.getDeleted())) {
            throw new BusinessException("评论不存在");
        }
        if (!isPublishedAndVisible(reply.getStatus(), reply.getVisibility())) {
            throw new BusinessException("当前评论不可举报");
        }
        if (reporterUserId.equals(reply.getUserId())) {
            throw new BusinessException("不能举报自己的评论");
        }
        ForumPost post = forumPostService.getById(reply.getPostId());
        if (post == null || Integer.valueOf(1).equals(post.getDeleted())) {
            throw new BusinessException("评论所属帖子不存在");
        }

        report.setTargetPostId(reply.getPostId());
        report.setTargetUserId(reply.getUserId());
        report.setTargetTitleSnapshot(post.getTitle());
        report.setTargetContentSnapshot(buildContentSnapshot(reply.getContent()));
    }

    /**
     * 同一用户对同一目标只保留一张待处理举报单。
     */
    private void validateDuplicatePendingReport(Long reporterUserId, Integer targetType, Long targetId) {
        long pendingCount = lambdaQuery()
                .eq(ContentReport::getReporterUserId, reporterUserId)
                .eq(ContentReport::getTargetType, targetType)
                .eq(ContentReport::getTargetId, targetId)
                .eq(ContentReport::getStatus, STATUS_PENDING)
                .eq(ContentReport::getDeleted, 0)
                .count();
        if (pendingCount > 0) {
            throw new BusinessException("你已经举报过该内容，请等待管理员处理");
        }
    }

    /**
     * 将内容转为适合举报列表展示的单行摘要。
     */
    private String buildContentSnapshot(String content) {
        String normalized = String.valueOf(content == null ? "" : content)
                .replaceAll("<[^>]+>", " ")
                .replaceAll("\\s+", " ")
                .trim();
        if (normalized.length() <= MAX_SNAPSHOT_LENGTH) {
            return normalized;
        }
        return normalized.substring(0, MAX_SNAPSHOT_LENGTH);
    }

    /**
     * 统一处理可选文本字段，避免落库纯空白字符串。
     */
    private String normalizeOptionalText(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }

    /**
     * 只有“已发布且可见”的内容才接受举报。
     */
    private boolean isPublishedAndVisible(Integer status, Integer visibility) {
        return Integer.valueOf(1).equals(status) && Integer.valueOf(1).equals(visibility);
    }
}
