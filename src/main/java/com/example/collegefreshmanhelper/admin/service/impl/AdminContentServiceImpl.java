package com.example.collegefreshmanhelper.admin.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.collegefreshmanhelper.admin.service.AdminContentService;
import com.example.collegefreshmanhelper.admin.service.AdminOperationLogService;
import com.example.collegefreshmanhelper.admin.vo.AdminPostVO;
import com.example.collegefreshmanhelper.admin.vo.AdminReplyVO;
import com.example.collegefreshmanhelper.common.model.PageResult;
import com.example.collegefreshmanhelper.common.exception.BusinessException;
import com.example.collegefreshmanhelper.forum.entity.ForumPost;
import com.example.collegefreshmanhelper.forum.entity.ForumPostImage;
import com.example.collegefreshmanhelper.forum.entity.ForumReply;
import com.example.collegefreshmanhelper.forum.service.ForumPostService;
import com.example.collegefreshmanhelper.forum.service.PostImageStorageService;
import com.example.collegefreshmanhelper.forum.service.impl.ForumPostImageServiceImpl;
import com.example.collegefreshmanhelper.forum.service.ForumReplyService;
import com.example.collegefreshmanhelper.user.entity.SysUser;
import com.example.collegefreshmanhelper.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminContentServiceImpl implements AdminContentService {

    private final ForumPostService forumPostService;
    private final ForumPostImageServiceImpl forumPostImageService;
    private final PostImageStorageService postImageStorageService;
    private final ForumReplyService forumReplyService;
    private final UserService userService;
    private final AdminOperationLogService adminOperationLogService;

    @Override
    public PageResult<AdminPostVO> pagePosts(long pageNum, long pageSize, String keyword, Integer status, Integer visibility, Long userId) {
        Page<ForumPost> page = new Page<>(pageNum, pageSize);
        // 后台“帖子管理”页默认只展示未被逻辑删除的帖子。
        // 删除操作本身只是将 deleted 置为 1，如果这里不加过滤，前端刷新后仍会看到同一条记录，
        // 用户会误以为“删除失败”。
        var query = forumPostService.lambdaQuery();
        query.eq(ForumPost::getDeleted, 0);
        if (StringUtils.hasText(keyword)) {
            String trimmedKeyword = keyword.trim();
            Set<Long> matchedUserIds = searchUserIds(trimmedKeyword);
            query.and(wrapper -> {
                wrapper.like(ForumPost::getTitle, trimmedKeyword)
                        .or()
                        .like(ForumPost::getContent, trimmedKeyword);
                if (!matchedUserIds.isEmpty()) {
                    wrapper.or().in(ForumPost::getUserId, matchedUserIds);
                }
            });
        }
        if (status != null) {
            query.eq(ForumPost::getStatus, status);
        }
        if (visibility != null) {
            query.eq(ForumPost::getVisibility, visibility);
        }
        if (userId != null) {
            query.eq(ForumPost::getUserId, userId);
        }
        query.orderByDesc(ForumPost::getCreatedAt).page(page);

        Map<Long, SysUser> userMap = loadUserMap(page.getRecords().stream().map(ForumPost::getUserId).collect(Collectors.toSet()));
        Page<AdminPostVO> resultPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        resultPage.setRecords(page.getRecords().stream().map(post -> toPostVO(post, userMap.get(post.getUserId()))).toList());
        return PageResult.of(resultPage);
    }

    @Override
    public PageResult<AdminReplyVO> pageReplies(long pageNum, long pageSize, String keyword, Long postId, Integer status, Integer visibility, Long userId) {
        Page<ForumReply> page = new Page<>(pageNum, pageSize);
        // 评论管理与帖子管理保持一致，默认隐藏已经逻辑删除的评论，
        // 避免管理员删除后列表仍然出现同一条评论。
        var query = forumReplyService.lambdaQuery();
        query.eq(ForumReply::getDeleted, 0);
        if (StringUtils.hasText(keyword)) {
            String trimmedKeyword = keyword.trim();
            Set<Long> matchedUserIds = searchUserIds(trimmedKeyword);
            Set<Long> matchedPostIds = searchPostIds(trimmedKeyword);
            query.and(wrapper -> {
                wrapper.like(ForumReply::getContent, trimmedKeyword);
                if (!matchedUserIds.isEmpty()) {
                    wrapper.or().in(ForumReply::getUserId, matchedUserIds)
                            .or().in(ForumReply::getReplyToUserId, matchedUserIds);
                }
                if (!matchedPostIds.isEmpty()) {
                    wrapper.or().in(ForumReply::getPostId, matchedPostIds);
                }
            });
        }
        if (postId != null) {
            query.eq(ForumReply::getPostId, postId);
        }
        if (status != null) {
            query.eq(ForumReply::getStatus, status);
        }
        if (visibility != null) {
            query.eq(ForumReply::getVisibility, visibility);
        }
        if (userId != null) {
            query.eq(ForumReply::getUserId, userId);
        }
        query.orderByDesc(ForumReply::getCreatedAt).page(page);

        Set<Long> postIds = page.getRecords().stream().map(ForumReply::getPostId).collect(Collectors.toSet());
        Set<Long> userIds = page.getRecords().stream()
                .flatMap(reply -> java.util.stream.Stream.of(reply.getUserId(), reply.getReplyToUserId()))
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, ForumPost> postMap = loadPostMap(postIds);
        Map<Long, SysUser> userMap = loadUserMap(userIds);

        Page<AdminReplyVO> resultPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        resultPage.setRecords(page.getRecords().stream().map(reply -> toReplyVO(reply, postMap, userMap)).toList());
        return PageResult.of(resultPage);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ForumPost updatePostVisibility(Long adminUserId, Long postId, boolean visible, String reason) {
        ForumPost post = forumPostService.getById(postId);
        if (post == null || Integer.valueOf(1).equals(post.getDeleted())) {
            throw new BusinessException("帖子不存在");
        }
        ForumPost before = copyPost(post);
        post.setVisibility(visible ? 1 : 0);
        post.setOperatorAdminId(adminUserId);
        post.setManualDeleteReason(reason);
        if (!visible) {
            post.setStatus(3);
        } else if (Integer.valueOf(3).equals(post.getStatus())) {
            post.setStatus(1);
        }
        forumPostService.updateById(post);
        adminOperationLogService.record(adminUserId, 2, postId, visible ? "SHOW_POST" : "HIDE_POST", before, post, reason);
        return post;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ForumPost deletePost(Long adminUserId, Long postId, String reason) {
        ForumPost post = forumPostService.getById(postId);
        if (post == null || Integer.valueOf(1).equals(post.getDeleted())) {
            throw new BusinessException("帖子不存在");
        }
        ForumPost before = copyPost(post);
        List<String> imageObjectKeys = listPostImageObjectKeys(postId);
        // “删除帖子”和“隐藏帖子”需要明确区分：
        // 1. 隐藏帖子：仅调整可见性/状态，后台仍可继续管理。
        // 2. 删除帖子：打 deleted 标记，并同步删除其下回复，确保帖子真正退出业务数据集。
        boolean updated = forumPostService.lambdaUpdate()
                .eq(ForumPost::getId, postId)
                .eq(ForumPost::getDeleted, 0)
                .set(ForumPost::getDeleted, 1)
                .set(ForumPost::getOperatorAdminId, adminUserId)
                .set(ForumPost::getManualDeleteReason, reason)
                .update();
        if (!updated) {
            throw new BusinessException("帖子删除失败，请刷新后重试");
        }

        List<ForumReply> replies = forumReplyService.lambdaQuery()
                .eq(ForumReply::getPostId, postId)
                .eq(ForumReply::getDeleted, 0)
                .list();
        if (!replies.isEmpty()) {
            forumReplyService.lambdaUpdate()
                    .eq(ForumReply::getPostId, postId)
                    .eq(ForumReply::getDeleted, 0)
                    .set(ForumReply::getDeleted, 1)
                    .set(ForumReply::getOperatorAdminId, adminUserId)
                    .set(ForumReply::getManualDeleteReason, reason)
                    .update();
        }
        forumPostImageService.lambdaUpdate()
                .eq(ForumPostImage::getPostId, postId)
                .eq(ForumPostImage::getDeleted, 0)
                .set(ForumPostImage::getDeleted, 1)
                .update();
        schedulePostImageDeletionAfterCommit(imageObjectKeys);
        post.setDeleted(1);
        post.setOperatorAdminId(adminUserId);
        post.setManualDeleteReason(reason);
        adminOperationLogService.record(adminUserId, 2, postId, "DELETE_POST", before, post, reason);
        return post;
    }

    /**
     * 将审核中或已驳回的帖子切换为已发布状态。
     *
     * <p>该入口主要服务于文本审核后的人工放行场景。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ForumPost approvePost(Long adminUserId, Long postId) {
        ForumPost post = forumPostService.getById(postId);
        if (post == null || Integer.valueOf(1).equals(post.getDeleted())) {
            throw new BusinessException("帖子不存在");
        }
        ForumPost before = copyPost(post);
        post.setStatus(1);
        post.setVisibility(1);
        post.setAuditReason(null);
        post.setOperatorAdminId(adminUserId);
        if (post.getPublishedAt() == null) {
            post.setPublishedAt(LocalDateTime.now());
        }
        forumPostService.updateById(post);
        // 图文帖人工审核通过后，将仍处于待审状态的图片一并置为通过，
        // 保证帖子主状态与图片子项状态保持一致。
        forumPostImageService.lambdaUpdate()
                .eq(com.example.collegefreshmanhelper.forum.entity.ForumPostImage::getPostId, postId)
                .eq(com.example.collegefreshmanhelper.forum.entity.ForumPostImage::getDeleted, 0)
                .ne(com.example.collegefreshmanhelper.forum.entity.ForumPostImage::getStatus, 2)
                .set(com.example.collegefreshmanhelper.forum.entity.ForumPostImage::getStatus, 1)
                .set(com.example.collegefreshmanhelper.forum.entity.ForumPostImage::getAuditReason, null)
                .update();
        adminOperationLogService.record(adminUserId, 2, postId, "APPROVE_POST", before, post, "人工审核通过帖子");
        return post;
    }

    /**
     * 将帖子驳回并写入明确原因，方便用户在“我的帖子”中看到审核反馈。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ForumPost rejectPost(Long adminUserId, Long postId, String reason) {
        ForumPost post = forumPostService.getById(postId);
        if (post == null || Integer.valueOf(1).equals(post.getDeleted())) {
            throw new BusinessException("帖子不存在");
        }
        ForumPost before = copyPost(post);
        post.setStatus(2);
        post.setVisibility(0);
        post.setAuditReason(reason);
        post.setOperatorAdminId(adminUserId);
        forumPostService.updateById(post);
        adminOperationLogService.record(adminUserId, 2, postId, "REJECT_POST", before, post, reason);
        return post;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ForumReply updateReplyVisibility(Long adminUserId, Long replyId, boolean visible, String reason) {
        ForumReply reply = forumReplyService.getById(replyId);
        if (reply == null || Integer.valueOf(1).equals(reply.getDeleted())) {
            throw new BusinessException("回复不存在");
        }
        ForumReply before = copyReply(reply);
        reply.setVisibility(visible ? 1 : 0);
        reply.setOperatorAdminId(adminUserId);
        reply.setManualDeleteReason(reason);
        if (!visible) {
            reply.setStatus(3);
        } else if (Integer.valueOf(3).equals(reply.getStatus())) {
            reply.setStatus(1);
        }
        forumReplyService.updateById(reply);
        adminOperationLogService.record(adminUserId, 3, replyId, visible ? "SHOW_REPLY" : "HIDE_REPLY", before, reply, reason);
        return reply;
    }

    /**
     * 将审核中或已驳回的评论切换为已发布状态。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ForumReply approveReply(Long adminUserId, Long replyId) {
        ForumReply reply = forumReplyService.getById(replyId);
        if (reply == null || Integer.valueOf(1).equals(reply.getDeleted())) {
            throw new BusinessException("回复不存在");
        }
        ForumReply before = copyReply(reply);
        reply.setStatus(1);
        reply.setVisibility(1);
        reply.setAuditReason(null);
        reply.setOperatorAdminId(adminUserId);
        forumReplyService.updateById(reply);
        adminOperationLogService.record(adminUserId, 3, replyId, "APPROVE_REPLY", before, reply, "人工审核通过评论");
        return reply;
    }

    /**
     * 仅允许驳回“审核中”的评论。
     *
     * <p>后台页面会隐藏非待审核评论的“驳回评论”按钮，但这里仍保留后端校验，
     * 防止绕过前端直接调用接口，把已发布或已处理的评论再次驳回。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ForumReply rejectReply(Long adminUserId, Long replyId, String reason) {
        ForumReply reply = forumReplyService.getById(replyId);
        if (reply == null || Integer.valueOf(1).equals(reply.getDeleted())) {
            throw new BusinessException("回复不存在");
        }
        if (!Integer.valueOf(0).equals(reply.getStatus())) {
            throw new BusinessException("只有待审核的评论才能驳回");
        }
        ForumReply before = copyReply(reply);
        reply.setStatus(2);
        reply.setVisibility(0);
        reply.setAuditReason(reason);
        reply.setOperatorAdminId(adminUserId);
        forumReplyService.updateById(reply);
        adminOperationLogService.record(adminUserId, 3, replyId, "REJECT_REPLY", before, reply, reason);
        return reply;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ForumReply deleteReply(Long adminUserId, Long replyId, String reason) {
        ForumReply reply = forumReplyService.getById(replyId);
        if (reply == null || Integer.valueOf(1).equals(reply.getDeleted())) {
            throw new BusinessException("回复不存在");
        }
        ForumReply before = copyReply(reply);
        // 根评论删除时，需要一并删除其子回复；同时只回收“已发布且可见”的计数，
        // 避免把原本未发布/已隐藏的回复重复扣减。
        List<ForumReply> repliesToDelete = collectRepliesToDelete(reply);
        List<Long> deleteIds = repliesToDelete.stream().map(ForumReply::getId).toList();
        long publishedReplyCount = repliesToDelete.stream()
                .filter(this::isPublishedAndVisibleReply)
                .count();

        forumReplyService.lambdaUpdate()
                .in(ForumReply::getId, deleteIds)
                .eq(ForumReply::getDeleted, 0)
                .set(ForumReply::getDeleted, 1)
                .set(ForumReply::getOperatorAdminId, adminUserId)
                .set(ForumReply::getManualDeleteReason, reason)
                .update();

        if (publishedReplyCount > 0) {
            forumPostService.lambdaUpdate()
                    .eq(ForumPost::getId, reply.getPostId())
                    .setSql("reply_count = GREATEST(IFNULL(reply_count, 0) - " + publishedReplyCount + ", 0)")
                    .update();
        }
        if (reply.getParentId() != null && reply.getParentId() > 0 && isPublishedAndVisibleReply(reply)) {
            forumReplyService.lambdaUpdate()
                    .eq(ForumReply::getId, reply.getParentId())
                    .eq(ForumReply::getDeleted, 0)
                    .setSql("child_count = GREATEST(IFNULL(child_count, 0) - 1, 0)")
                    .update();
        }

        reply.setDeleted(1);
        reply.setOperatorAdminId(adminUserId);
        reply.setManualDeleteReason(reason);
        adminOperationLogService.record(adminUserId, 3, replyId, "DELETE_REPLY", before, reply, reason);
        return reply;
    }

    private List<ForumReply> collectRepliesToDelete(ForumReply reply) {
        boolean isRootReply = reply.getParentId() == null || reply.getParentId() == 0;
        if (!isRootReply) {
            return List.of(reply);
        }
        return forumReplyService.lambdaQuery()
                .eq(ForumReply::getPostId, reply.getPostId())
                .eq(ForumReply::getDeleted, 0)
                .and(wrapper -> wrapper.eq(ForumReply::getId, reply.getId()).or().eq(ForumReply::getParentId, reply.getId()))
                .list();
    }

    private boolean isPublishedAndVisibleReply(ForumReply reply) {
        return Integer.valueOf(1).equals(reply.getStatus()) && Integer.valueOf(1).equals(reply.getVisibility());
    }

    private Map<Long, SysUser> loadUserMap(Set<Long> userIds) {
        if (userIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return userService.listByIds(userIds).stream()
                .collect(Collectors.toMap(SysUser::getId, Function.identity()));
    }

    private Map<Long, ForumPost> loadPostMap(Set<Long> postIds) {
        if (postIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return forumPostService.listByIds(postIds).stream()
                .collect(Collectors.toMap(ForumPost::getId, Function.identity()));
    }

    private Set<Long> searchUserIds(String keyword) {
        return userService.lambdaQuery()
                .eq(SysUser::getDeleted, 0)
                .and(wrapper -> {
                    wrapper.like(SysUser::getEmail, keyword)
                            .or()
                            .like(SysUser::getNickname, keyword);
                    if (keyword.chars().allMatch(Character::isDigit)) {
                        wrapper.or().eq(SysUser::getId, Long.valueOf(keyword));
                    }
                })
                .list()
                .stream()
                .map(SysUser::getId)
                .collect(Collectors.toSet());
    }

    private Set<Long> searchPostIds(String keyword) {
        return forumPostService.lambdaQuery()
                .eq(ForumPost::getDeleted, 0)
                .and(wrapper -> {
                    wrapper.like(ForumPost::getTitle, keyword)
                            .or()
                            .like(ForumPost::getContent, keyword);
                    if (keyword.chars().allMatch(Character::isDigit)) {
                        wrapper.or().eq(ForumPost::getId, Long.valueOf(keyword));
                    }
                })
                .list()
                .stream()
                .map(ForumPost::getId)
                .collect(Collectors.toSet());
    }

    private AdminPostVO toPostVO(ForumPost post, SysUser author) {
        AdminPostVO vo = new AdminPostVO();
        vo.setId(post.getId());
        vo.setUserId(post.getUserId());
        vo.setAuthorNickname(author == null ? "未知用户" : author.getNickname());
        vo.setTitle(post.getTitle());
        vo.setContentPreview(stripHtml(post.getContent()));
        vo.setTags(post.getTags());
        vo.setFirstImageUrl(post.getFirstImageUrl());
        vo.setImageCount(defaultZero(post.getImageCount()));
        vo.setStatus(post.getStatus());
        vo.setVisibility(post.getVisibility());
        vo.setDeleted(post.getDeleted());
        vo.setViewCount(defaultZero(post.getViewCount()));
        vo.setReplyCount(defaultZero(post.getReplyCount()));
        vo.setLikeCount(defaultZero(post.getLikeCount()));
        vo.setPublishedAt(post.getPublishedAt());
        vo.setLastReplyAt(post.getLastReplyAt());
        vo.setOperatorAdminId(post.getOperatorAdminId());
        vo.setAuditReason(post.getAuditReason());
        vo.setManualDeleteReason(post.getManualDeleteReason());
        vo.setCreatedAt(post.getCreatedAt());
        return vo;
    }

    private List<String> listPostImageObjectKeys(Long postId) {
        return forumPostImageService.lambdaQuery()
                .eq(ForumPostImage::getPostId, postId)
                .eq(ForumPostImage::getDeleted, 0)
                .list()
                .stream()
                .map(ForumPostImage::getObjectKey)
                .filter(java.util.Objects::nonNull)
                .filter(key -> !key.isBlank())
                .toList();
    }

    /**
     * 正式图片对象在事务提交后再删除，避免后台删帖事务回滚时丢失原始文件。
     */
    private void schedulePostImageDeletionAfterCommit(List<String> objectKeys) {
        if (objectKeys == null || objectKeys.isEmpty()) {
            return;
        }
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            objectKeys.forEach(postImageStorageService::deleteObjectQuietly);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                objectKeys.forEach(postImageStorageService::deleteObjectQuietly);
            }
        });
    }

    private AdminReplyVO toReplyVO(ForumReply reply, Map<Long, ForumPost> postMap, Map<Long, SysUser> userMap) {
        ForumPost post = postMap.get(reply.getPostId());
        SysUser author = userMap.get(reply.getUserId());
        SysUser replyToUser = userMap.get(reply.getReplyToUserId());
        AdminReplyVO vo = new AdminReplyVO();
        vo.setId(reply.getId());
        vo.setPostId(reply.getPostId());
        vo.setPostTitle(post == null ? null : post.getTitle());
        vo.setUserId(reply.getUserId());
        vo.setAuthorNickname(author == null ? "未知用户" : author.getNickname());
        vo.setParentId(reply.getParentId());
        vo.setReplyToReplyId(reply.getReplyToReplyId());
        vo.setReplyToUserId(reply.getReplyToUserId());
        vo.setReplyToUserNickname(replyToUser == null ? null : replyToUser.getNickname());
        vo.setContentPreview(stripHtml(reply.getContent()));
        vo.setStatus(reply.getStatus());
        vo.setVisibility(reply.getVisibility());
        vo.setDeleted(reply.getDeleted());
        vo.setLikeCount(defaultZero(reply.getLikeCount()));
        vo.setChildCount(defaultZero(reply.getChildCount()));
        vo.setQaSyncStatus(reply.getQaSyncStatus());
        vo.setAuditReason(reply.getAuditReason());
        vo.setOperatorAdminId(reply.getOperatorAdminId());
        vo.setManualDeleteReason(reply.getManualDeleteReason());
        vo.setCreatedAt(reply.getCreatedAt());
        return vo;
    }

    private int defaultZero(Integer value) {
        return value == null ? 0 : value;
    }

    private String stripHtml(String value) {
        if (value == null) {
            return "";
        }
        return value.replaceAll("<[^>]+>", " ").replaceAll("\\s+", " ").trim();
    }

    private ForumPost copyPost(ForumPost source) {
        ForumPost target = new ForumPost();
        target.setId(source.getId());
        target.setStatus(source.getStatus());
        target.setVisibility(source.getVisibility());
        target.setDeleted(source.getDeleted());
        target.setOperatorAdminId(source.getOperatorAdminId());
        target.setManualDeleteReason(source.getManualDeleteReason());
        return target;
    }

    private ForumReply copyReply(ForumReply source) {
        ForumReply target = new ForumReply();
        target.setId(source.getId());
        target.setStatus(source.getStatus());
        target.setVisibility(source.getVisibility());
        target.setDeleted(source.getDeleted());
        target.setOperatorAdminId(source.getOperatorAdminId());
        target.setManualDeleteReason(source.getManualDeleteReason());
        return target;
    }
}
