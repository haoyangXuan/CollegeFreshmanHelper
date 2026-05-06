package com.example.collegefreshmanhelper.forum.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.collegefreshmanhelper.common.config.AliyunOssProperties;
import com.example.collegefreshmanhelper.common.exception.BusinessException;
import com.example.collegefreshmanhelper.forum.dto.ForumPostCreateRequest;
import com.example.collegefreshmanhelper.forum.entity.ForumPost;
import com.example.collegefreshmanhelper.forum.entity.ForumPostImage;
import com.example.collegefreshmanhelper.forum.entity.ForumPostImageUpload;
import com.example.collegefreshmanhelper.forum.entity.ForumReply;
import com.example.collegefreshmanhelper.forum.mapper.ForumPostMapper;
import com.example.collegefreshmanhelper.forum.mapper.ForumReplyMapper;
import com.example.collegefreshmanhelper.forum.service.ForumLikeService;
import com.example.collegefreshmanhelper.forum.service.ForumPostImageUploadService;
import com.example.collegefreshmanhelper.forum.service.ForumPostService;
import com.example.collegefreshmanhelper.forum.service.ImageModerationService;
import com.example.collegefreshmanhelper.forum.service.PostImageStorageService;
import com.example.collegefreshmanhelper.forum.service.TextModerationService;
import com.example.collegefreshmanhelper.forum.vo.ForumAuthorVO;
import com.example.collegefreshmanhelper.forum.vo.ForumPostDetailVO;
import com.example.collegefreshmanhelper.forum.vo.ForumPostSummaryVO;
import com.example.collegefreshmanhelper.forum.vo.ImageModerationResult;
import com.example.collegefreshmanhelper.forum.vo.TextModerationResult;
import com.example.collegefreshmanhelper.user.entity.SysUser;
import com.example.collegefreshmanhelper.user.entity.UserStats;
import com.example.collegefreshmanhelper.user.service.UserService;
import com.example.collegefreshmanhelper.user.service.UserStatsService;
import com.example.collegefreshmanhelper.user.service.UserTitleDisplayService;
import com.example.collegefreshmanhelper.user.service.UserTitleMetrics;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ForumPostServiceImpl extends ServiceImpl<ForumPostMapper, ForumPost> implements ForumPostService {

    private static final long VIEW_DEDUP_HOURS = 12L;
    private static final String POST_VIEW_USER_KEY_PREFIX = "forum:view:post:user:";
    private static final String USER_DELETE_REASON = "用户自行删除";

    private final ForumPostImageServiceImpl forumPostImageService;
    private final ForumReplyMapper forumReplyMapper;
    private final ForumLikeService forumLikeService;
    private final UserService userService;
    private final UserStatsService userStatsService;
    private final UserTitleDisplayService userTitleDisplayService;
    private final StringRedisTemplate stringRedisTemplate;
    private final TextModerationService textModerationService;
    private final ImageModerationService imageModerationService;
    private final ForumPostImageUploadService forumPostImageUploadService;
    private final PostImageStorageService postImageStorageService;
    private final AliyunOssProperties aliyunOssProperties;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ForumPost createPost(Long currentUserId, ForumPostCreateRequest request) {
        userService.getActiveUserById(currentUserId);
        List<ForumPostImageUpload> uploads = forumPostImageUploadService.loadBindableUploads(currentUserId, request.getImageUploadIds());
        boolean hasImages = !uploads.isEmpty();
        LocalDateTime now = LocalDateTime.now();
        TextModerationResult textModerationResult = textModerationService.moderatePost(request.getTitle(), request.getContent());
        List<ImageAuditSnapshot> imageAuditSnapshots = moderateImages(uploads);
        PostAuditDecision auditDecision = resolvePostAuditDecision(hasImages, textModerationResult, imageAuditSnapshots);
        List<PostImageStorageService.PromoteResult> promotedImages = List.of();

        try {
            ForumPost post = new ForumPost();
            post.setUserId(currentUserId);
            post.setTitle(request.getTitle());
            post.setContent(request.getContent());
            post.setContentType(hasImages ? 2 : 1);
            post.setFirstImageUrl(null);
            post.setImageCount(uploads.size());
            post.setTags(request.getTags());
            post.setViewCount(0);
            post.setReplyCount(0);
            post.setLikeCount(0);
            post.setCollectCount(0);
            post.setStatus(auditDecision.status());
            post.setVisibility(auditDecision.visibility());
            post.setAuditReason(auditDecision.reason());
            post.setPublishedAt(post.getStatus() == 1 ? now : null);
            post.setLastReplyAt(null);
            post.setDeleted(0);
            save(post);

            if (hasImages) {
                promotedImages = promoteTempImages(currentUserId, uploads);
                post.setFirstImageUrl(promotedImages.get(0).imageUrl());
                updateById(post);
                savePostImages(post.getId(), uploads, promotedImages, imageAuditSnapshots);
                forumPostImageUploadService.markUploadsBound(uploads.stream().map(ForumPostImageUpload::getId).toList(), post.getId());
                deleteTempObjectsQuietly(uploads);
            }
            return post;
        } catch (Exception exception) {
            deletePromotedObjectsQuietly(promotedImages);
            throw exception;
        }
    }

    /**
     * 统一计算新帖子首次落库状态。
     *
     * <p>状态规则：
     * 1. 任一文本或图片命中拒绝：整帖直接驳回。
     * 2. 文本通过且图片全部通过：直接发布。
     * 3. 仅当文本/图片返回复核结论，或审核调用异常时，才进入人工审核。
     */
    private PostAuditDecision resolvePostAuditDecision(boolean hasImages,
                                                       TextModerationResult textResult,
                                                       List<ImageAuditSnapshot> imageAuditSnapshots) {
        if (textResult != null && textResult.getDecision() == TextModerationResult.Decision.REJECT) {
            return new PostAuditDecision(2, 0, buildPostAuditReason(textResult.getReason(), imageAuditSnapshots));
        }
        if (imageAuditSnapshots.stream().anyMatch(snapshot -> snapshot.result().getDecision() == ImageModerationResult.Decision.REJECT)) {
            return new PostAuditDecision(2, 0, buildPostAuditReason(textResult == null ? null : textResult.getReason(), imageAuditSnapshots));
        }
        if (!hasImages) {
            if (textResult == null || textResult.getDecision() == TextModerationResult.Decision.PASS) {
                return new PostAuditDecision(1, 1, null);
            }
            return new PostAuditDecision(0, 0, textResult.getReason());
        }
        boolean textNeedsReview = textResult != null && textResult.getDecision() == TextModerationResult.Decision.REVIEW;
        boolean imageNeedsReview = imageAuditSnapshots.stream()
                .anyMatch(snapshot -> snapshot.result().getDecision() == ImageModerationResult.Decision.REVIEW);
        if (!textNeedsReview && !imageNeedsReview) {
            return new PostAuditDecision(1, 1, null);
        }
        String reason = buildPostAuditReason(textResult == null ? null : textResult.getReason(), imageAuditSnapshots);
        if (reason == null || reason.isBlank()) {
            reason = "图文帖子需人工审核";
        }
        return new PostAuditDecision(0, 0, reason);
    }

    private List<ImageAuditSnapshot> moderateImages(List<ForumPostImageUpload> uploads) {
        if (uploads.isEmpty()) {
            return List.of();
        }
        return uploads.stream()
                .map(upload -> new ImageAuditSnapshot(
                        upload,
                        imageModerationService.moderatePostImage(
                                aliyunOssProperties.getBucketName(),
                                upload.getObjectKey(),
                                aliyunOssProperties.getRegionId()
                        )
                ))
                .toList();
    }

    private List<PostImageStorageService.PromoteResult> promoteTempImages(Long currentUserId, List<ForumPostImageUpload> uploads) {
        return uploads.stream()
                .map(upload -> postImageStorageService.promoteTempImage(currentUserId, upload.getObjectKey()))
                .toList();
    }

    private void savePostImages(Long postId,
                                List<ForumPostImageUpload> uploads,
                                List<PostImageStorageService.PromoteResult> promotedImages,
                                List<ImageAuditSnapshot> imageAuditSnapshots) {
        for (int i = 0; i < uploads.size(); i++) {
            ForumPostImageUpload upload = uploads.get(i);
            PostImageStorageService.PromoteResult promotedImage = promotedImages.get(i);
            ImageModerationResult moderationResult = imageAuditSnapshots.get(i).result();

            ForumPostImage image = new ForumPostImage();
            image.setPostId(postId);
            image.setImageUrl(promotedImage.imageUrl());
            image.setObjectKey(promotedImage.objectKey());
            image.setSortNo(i + 1);
            image.setWidth(upload.getWidth());
            image.setHeight(upload.getHeight());
            image.setStatus(resolveImageStatus(moderationResult));
            image.setAuditReason(resolveImageAuditReason(moderationResult));
            image.setDeleted(0);
            forumPostImageService.save(image);
        }
    }

    private int resolveImageStatus(ImageModerationResult moderationResult) {
        if (moderationResult == null) {
            return 0;
        }
        if (moderationResult.getDecision() == ImageModerationResult.Decision.REJECT) {
            return 2;
        }
        if (moderationResult.getDecision() == ImageModerationResult.Decision.PASS) {
            return 1;
        }
        return 0;
    }

    private String resolveImageAuditReason(ImageModerationResult moderationResult) {
        if (moderationResult == null || moderationResult.getDecision() == ImageModerationResult.Decision.PASS) {
            return null;
        }
        return moderationResult.getReason();
    }

    private String buildPostAuditReason(String textReason, List<ImageAuditSnapshot> imageAuditSnapshots) {
        LinkedHashSet<String> reasons = new LinkedHashSet<>();
        if (textReason != null && !textReason.isBlank()) {
            reasons.add(textReason.trim());
        }
        for (int i = 0; i < imageAuditSnapshots.size(); i++) {
            String imageReason = imageAuditSnapshots.get(i).result().getReason();
            if (imageReason != null && !imageReason.isBlank()) {
                reasons.add("图片" + (i + 1) + ": " + imageReason.trim());
            }
        }
        return reasons.isEmpty() ? null : String.join("；", reasons);
    }

    private void deletePromotedObjectsQuietly(List<PostImageStorageService.PromoteResult> promotedImages) {
        for (PostImageStorageService.PromoteResult promotedImage : promotedImages) {
            postImageStorageService.deleteObjectQuietly(promotedImage.objectKey());
        }
    }

    private void deleteTempObjectsQuietly(List<ForumPostImageUpload> uploads) {
        for (ForumPostImageUpload upload : uploads) {
            postImageStorageService.deleteObjectQuietly(upload.getObjectKey());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteOwnPost(Long currentUserId, Long postId) {
        userService.getActiveUserById(currentUserId);
        ForumPost post = getById(postId);
        if (post == null || Integer.valueOf(1).equals(post.getDeleted())) {
            throw new BusinessException("帖子不存在");
        }
        if (!Objects.equals(post.getUserId(), currentUserId)) {
            throw new BusinessException("只能删除自己发布的帖子");
        }
        List<String> imageObjectKeys = listPostImageObjectKeys(postId);

        lambdaUpdate()
                .eq(ForumPost::getId, postId)
                .eq(ForumPost::getDeleted, 0)
                .set(ForumPost::getDeleted, 1)
                .set(ForumPost::getVisibility, 0)
                .set(ForumPost::getManualDeleteReason, USER_DELETE_REASON)
                .update();

        List<Long> replyIds = forumReplyMapper.selectList(
                        com.baomidou.mybatisplus.core.toolkit.Wrappers.lambdaQuery(ForumReply.class)
                                .eq(ForumReply::getPostId, postId)
                                .eq(ForumReply::getDeleted, 0)
                                .orderByAsc(ForumReply::getId))
                .stream()
                .map(ForumReply::getId)
                .toList();
        if (!replyIds.isEmpty()) {
            com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<ForumReply> wrapper =
                    com.baomidou.mybatisplus.core.toolkit.Wrappers.lambdaUpdate(ForumReply.class)
                            .in(ForumReply::getId, replyIds)
                            .set(ForumReply::getDeleted, 1)
                            .set(ForumReply::getVisibility, 0)
                            .set(ForumReply::getManualDeleteReason, USER_DELETE_REASON);
            forumReplyMapper.update(null, wrapper);
        }

        forumPostImageService.lambdaUpdate()
                .eq(ForumPostImage::getPostId, postId)
                .eq(ForumPostImage::getDeleted, 0)
                .set(ForumPostImage::getDeleted, 1)
                .update();
        schedulePostImageDeletionAfterCommit(imageObjectKeys);
    }

    @Override
    public ForumPostDetailVO getPostDetail(Long postId, boolean incrementView, Long currentUserId) {
        ForumPost post = lambdaQuery()
                .eq(ForumPost::getId, postId)
                .eq(ForumPost::getDeleted, 0)
                .one();
        if (post == null) {
            throw new BusinessException("帖子不存在");
        }
        if (!canAccessPostDetail(post, currentUserId)) {
            throw new BusinessException("帖子不存在");
        }
        if (shouldIncrementView(postId, currentUserId, incrementView)) {
            lambdaUpdate()
                    .eq(ForumPost::getId, postId)
                    .setSql("view_count = IFNULL(view_count, 0) + 1")
                    .update();
            post.setViewCount(defaultZero(post.getViewCount()) + 1);
        }

        List<String> imageUrls = forumPostImageService.lambdaQuery()
                .eq(ForumPostImage::getPostId, postId)
                .eq(ForumPostImage::getDeleted, 0)
                .orderByAsc(ForumPostImage::getSortNo)
                .list()
                .stream()
                .map(ForumPostImage::getImageUrl)
                .toList();
        ForumAuthorVO author = buildAuthor(post.getUserId());
        return new ForumPostDetailVO(post, author, forumLikeService.hasPostLike(postId, currentUserId), imageUrls);
    }

    @Override
    public Page<ForumPostSummaryVO> pagePublishedPosts(long pageNum, long pageSize, String sortType, String tag, Long currentUserId) {
        String normalizedSortType = sortType == null ? "latest" : sortType.trim().toLowerCase(Locale.ROOT);
        String normalizedTag = tag == null ? null : tag.trim();
        Page<ForumPost> page = new Page<>(pageNum, pageSize);
        var query = lambdaQuery()
                .eq(ForumPost::getDeleted, 0)
                .eq(ForumPost::getVisibility, 1)
                .eq(ForumPost::getStatus, 1)
                .eq(normalizedTag != null && !normalizedTag.isEmpty(), ForumPost::getTags, normalizedTag);
        if ("hottest".equals(normalizedSortType)) {
            query.orderByDesc(ForumPost::getLikeCount)
                    .orderByDesc(ForumPost::getReplyCount)
                    .orderByDesc(ForumPost::getViewCount)
                    .orderByDesc(ForumPost::getPublishedAt)
                    .orderByDesc(ForumPost::getCreatedAt);
        } else {
            query.orderByDesc(ForumPost::getPublishedAt)
                    .orderByDesc(ForumPost::getCreatedAt);
        }
        query.page(page);
        userTitleDisplayService.syncUserTitles(page.getRecords().stream().map(ForumPost::getUserId).collect(Collectors.toSet()));
        Map<Long, SysUser> userMap = loadUserMap(page.getRecords().stream().map(ForumPost::getUserId).collect(Collectors.toSet()));
        Map<Long, UserStats> statsMap = loadStatsMap(page.getRecords().stream().map(ForumPost::getUserId).collect(Collectors.toSet()));
        Map<Long, UserTitleMetrics> metricsMap = userTitleDisplayService.buildMetricsMap(userMap.keySet(), statsMap);
        Map<Long, String> titleMap = userTitleDisplayService.findWearingTitles(page.getRecords().stream().map(ForumPost::getUserId).collect(Collectors.toSet()));
        Map<Long, Boolean> likeStatusMap = forumLikeService.batchPostLikeStatus(page.getRecords().stream().map(ForumPost::getId).collect(Collectors.toSet()), currentUserId);

        Page<ForumPostSummaryVO> resultPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        resultPage.setRecords(page.getRecords().stream().map(post -> toSummaryVO(post, userMap, metricsMap, titleMap, likeStatusMap)).toList());
        return resultPage;
    }

    private ForumPostSummaryVO toSummaryVO(ForumPost post, Map<Long, SysUser> userMap, Map<Long, UserTitleMetrics> metricsMap, Map<Long, String> titleMap, Map<Long, Boolean> likeStatusMap) {
        ForumPostSummaryVO summaryVO = new ForumPostSummaryVO();
        summaryVO.setId(post.getId());
        summaryVO.setTitle(post.getTitle());
        summaryVO.setContentPreview(stripHtml(post.getContent()));
        summaryVO.setTags(post.getTags());
        summaryVO.setReplyCount(defaultZero(post.getReplyCount()));
        summaryVO.setLikeCount(defaultZero(post.getLikeCount()));
        summaryVO.setViewCount(defaultZero(post.getViewCount()));
        summaryVO.setImageCount(defaultZero(post.getImageCount()));
        summaryVO.setFirstImageUrl(post.getFirstImageUrl());
        summaryVO.setLiked(Boolean.TRUE.equals(likeStatusMap.get(post.getId())));
        summaryVO.setPublishedAt(post.getPublishedAt());
        summaryVO.setCreatedAt(post.getCreatedAt());
        summaryVO.setAuthor(buildAuthor(post.getUserId(), userMap, metricsMap, titleMap));
        return summaryVO;
    }

    private ForumAuthorVO buildAuthor(Long userId) {
        userTitleDisplayService.syncUserTitle(userId);
        Map<Long, SysUser> userMap = loadUserMap(Collections.singleton(userId));
        Map<Long, UserStats> statsMap = loadStatsMap(Collections.singleton(userId));
        Map<Long, UserTitleMetrics> metricsMap = userTitleDisplayService.buildMetricsMap(Collections.singleton(userId), statsMap);
        Map<Long, String> titleMap = userTitleDisplayService.findWearingTitles(Collections.singleton(userId));
        return buildAuthor(userId, userMap, metricsMap, titleMap);
    }

    private ForumAuthorVO buildAuthor(Long userId, Map<Long, SysUser> userMap, Map<Long, UserTitleMetrics> metricsMap, Map<Long, String> titleMap) {
        SysUser user = userMap.get(userId);
        String wearingTitle = titleMap.get(userId);
        if (user == null) {
            return new ForumAuthorVO(userId, "匿名用户", null, null, false);
        }
        return new ForumAuthorVO(
                user.getId(),
                user.getNickname(),
                user.getAvatarUrl(),
                wearingTitle != null ? wearingTitle : userTitleDisplayService.resolveAutomaticTitle(metricsMap.get(userId)),
                wearingTitle != null
        );
    }

    private Map<Long, SysUser> loadUserMap(java.util.Set<Long> userIds) {
        if (userIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return userService.listByIds(userIds).stream()
                .collect(Collectors.toMap(SysUser::getId, Function.identity()));
    }

    private Map<Long, UserStats> loadStatsMap(java.util.Set<Long> userIds) {
        if (userIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return userStatsService.listByIds(userIds).stream()
                .collect(Collectors.toMap(UserStats::getUserId, Function.identity()));
    }

    private int defaultZero(Integer value) {
        return value == null ? 0 : value;
    }

    private boolean shouldIncrementView(Long postId, Long currentUserId, boolean incrementView) {
        if (!incrementView) {
            return false;
        }
        if (currentUserId == null) {
            return true;
        }
        String key = postViewUserKey(postId, currentUserId);
        Boolean firstVisit = stringRedisTemplate.opsForValue().setIfAbsent(key, "1", VIEW_DEDUP_HOURS, TimeUnit.HOURS);
        return Boolean.TRUE.equals(firstVisit);
    }

    /**
     * 控制未发布 / 不可见帖子详情的可访问范围。
     *
     * <p>审核中的帖子、驳回帖子和隐藏帖子不应对普通访客开放；
     * 仅作者本人和管理员可进入详情页查看。
     */
    private boolean canAccessPostDetail(ForumPost post, Long currentUserId) {
        boolean publishedAndVisible = Integer.valueOf(1).equals(post.getStatus()) && Integer.valueOf(1).equals(post.getVisibility());
        if (publishedAndVisible) {
            return true;
        }
        if (currentUserId == null) {
            return false;
        }
        if (Objects.equals(post.getUserId(), currentUserId)) {
            return true;
        }
        SysUser currentUser = userService.getById(currentUserId);
        return currentUser != null && currentUser.getRole() != null && currentUser.getRole() >= 8;
    }

    private String postViewUserKey(Long postId, Long userId) {
        return POST_VIEW_USER_KEY_PREFIX + postId + ":" + userId;
    }

    private String stripHtml(String value) {
        if (value == null) {
            return "";
        }
        return value.replaceAll("<[^>]+>", " ").replaceAll("\\s+", " ").trim();
    }

    private List<String> listPostImageObjectKeys(Long postId) {
        return forumPostImageService.lambdaQuery()
                .eq(ForumPostImage::getPostId, postId)
                .eq(ForumPostImage::getDeleted, 0)
                .list()
                .stream()
                .map(ForumPostImage::getObjectKey)
                .filter(Objects::nonNull)
                .filter(key -> !key.isBlank())
                .toList();
    }

    /**
     * 正式图片删除放到事务提交后执行，避免数据库回滚时提前清空 OSS 对象。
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

    private record PostAuditDecision(int status, int visibility, String reason) {
    }

    private record ImageAuditSnapshot(ForumPostImageUpload upload, ImageModerationResult result) {
    }
}
