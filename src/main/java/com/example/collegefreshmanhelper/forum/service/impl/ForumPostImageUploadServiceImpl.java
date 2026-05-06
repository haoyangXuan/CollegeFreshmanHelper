package com.example.collegefreshmanhelper.forum.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.collegefreshmanhelper.common.config.AliyunOssProperties;
import com.example.collegefreshmanhelper.common.exception.BusinessException;
import com.example.collegefreshmanhelper.forum.entity.ForumPostImageUpload;
import com.example.collegefreshmanhelper.forum.mapper.ForumPostImageUploadMapper;
import com.example.collegefreshmanhelper.forum.service.ForumPostImageUploadService;
import com.example.collegefreshmanhelper.forum.service.PostImageStorageService;
import com.example.collegefreshmanhelper.forum.vo.ForumPostImageUploadVO;
import com.example.collegefreshmanhelper.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ForumPostImageUploadServiceImpl extends ServiceImpl<ForumPostImageUploadMapper, ForumPostImageUpload> implements ForumPostImageUploadService {

    private static final int STATUS_TEMP = 0;
    private static final int STATUS_BOUND = 1;
    private static final int STATUS_DELETED = 2;

    private final UserService userService;
    private final PostImageStorageService postImageStorageService;
    private final AliyunOssProperties aliyunOssProperties;
    private final StringRedisTemplate stringRedisTemplate;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ForumPostImageUploadVO uploadTempImage(Long currentUserId, String clientIp, MultipartFile imageFile) {
        userService.getActiveUserById(currentUserId);
        checkRateLimit(currentUserId, clientIp);
        checkDailyLimit(currentUserId);

        PostImageStorageService.UploadResult uploadResult = postImageStorageService.uploadTempImage(currentUserId, imageFile);
        ForumPostImageUpload upload = new ForumPostImageUpload();
        upload.setUserId(currentUserId);
        upload.setImageUrl(uploadResult.imageUrl());
        upload.setObjectKey(uploadResult.objectKey());
        upload.setContentType(uploadResult.contentType());
        upload.setFileSize(uploadResult.fileSize());
        upload.setWidth(uploadResult.width());
        upload.setHeight(uploadResult.height());
        upload.setStatus(STATUS_TEMP);
        upload.setBoundPostId(null);
        upload.setExpireAt(LocalDateTime.now().plusHours(aliyunOssProperties.getPostImageTempExpireHours()));
        upload.setDeleted(0);
        save(upload);
        increaseDailyCount(currentUserId);

        ForumPostImageUploadVO vo = new ForumPostImageUploadVO();
        vo.setUploadId(upload.getId());
        vo.setImageUrl(upload.getImageUrl());
        vo.setContentType(upload.getContentType());
        vo.setFileSize(upload.getFileSize());
        vo.setWidth(upload.getWidth());
        vo.setHeight(upload.getHeight());
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteTempImage(Long currentUserId, Long uploadId) {
        userService.getActiveUserById(currentUserId);
        ForumPostImageUpload upload = getById(uploadId);
        if (upload == null || Integer.valueOf(1).equals(upload.getDeleted()) || !currentUserId.equals(upload.getUserId())) {
            throw new BusinessException("图片不存在");
        }
        if (!Integer.valueOf(STATUS_TEMP).equals(upload.getStatus())) {
            throw new BusinessException("图片已绑定帖子，不能删除");
        }
        lambdaUpdate()
                .eq(ForumPostImageUpload::getId, uploadId)
                .eq(ForumPostImageUpload::getDeleted, 0)
                .set(ForumPostImageUpload::getStatus, STATUS_DELETED)
                .set(ForumPostImageUpload::getDeleted, 1)
                .update();
        postImageStorageService.deleteObjectQuietly(upload.getObjectKey());
    }

    @Override
    public List<ForumPostImageUpload> loadBindableUploads(Long currentUserId, List<Long> uploadIds) {
        if (uploadIds == null || uploadIds.isEmpty()) {
            return List.of();
        }
        if (uploadIds.size() > aliyunOssProperties.getPostImageMaxCountPerPost()) {
            throw new BusinessException("单帖最多上传 " + aliyunOssProperties.getPostImageMaxCountPerPost() + " 张图片");
        }
        List<ForumPostImageUpload> uploads = lambdaQuery()
                .in(ForumPostImageUpload::getId, uploadIds)
                .eq(ForumPostImageUpload::getUserId, currentUserId)
                .eq(ForumPostImageUpload::getDeleted, 0)
                .list();
        if (uploads.size() != uploadIds.size()) {
            throw new BusinessException("存在无效或无权限使用的图片");
        }
        Map<Long, ForumPostImageUpload> uploadMap = uploads.stream().collect(Collectors.toMap(ForumPostImageUpload::getId, item -> item));
        List<ForumPostImageUpload> orderedUploads = uploadIds.stream().map(uploadMap::get).toList();
        Set<Long> distinctIds = orderedUploads.stream().map(ForumPostImageUpload::getId).collect(Collectors.toSet());
        if (distinctIds.size() != orderedUploads.size()) {
            throw new BusinessException("帖子图片不能重复提交");
        }
        LocalDateTime now = LocalDateTime.now();
        for (ForumPostImageUpload upload : orderedUploads) {
            if (!Integer.valueOf(STATUS_TEMP).equals(upload.getStatus())) {
                throw new BusinessException("存在已失效的图片，请重新上传");
            }
            if (upload.getExpireAt() != null && upload.getExpireAt().isBefore(now)) {
                throw new BusinessException("存在已过期的图片，请重新上传");
            }
        }
        return orderedUploads;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markUploadsBound(List<Long> uploadIds, Long postId) {
        if (uploadIds == null || uploadIds.isEmpty()) {
            return;
        }
        lambdaUpdate()
                .in(ForumPostImageUpload::getId, uploadIds)
                .eq(ForumPostImageUpload::getDeleted, 0)
                .set(ForumPostImageUpload::getStatus, STATUS_BOUND)
                .set(ForumPostImageUpload::getBoundPostId, postId)
                .set(ForumPostImageUpload::getExpireAt, null)
                .update();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cleanupExpiredTempImages() {
        List<ForumPostImageUpload> expiredUploads = lambdaQuery()
                .eq(ForumPostImageUpload::getDeleted, 0)
                .eq(ForumPostImageUpload::getStatus, STATUS_TEMP)
                .le(ForumPostImageUpload::getExpireAt, LocalDateTime.now())
                .last("limit 200")
                .list();
        if (expiredUploads.isEmpty()) {
            return;
        }
        for (ForumPostImageUpload upload : expiredUploads) {
            postImageStorageService.deleteObjectQuietly(upload.getObjectKey());
        }
        lambdaUpdate()
                .in(ForumPostImageUpload::getId, expiredUploads.stream().map(ForumPostImageUpload::getId).toList())
                .set(ForumPostImageUpload::getStatus, STATUS_DELETED)
                .set(ForumPostImageUpload::getDeleted, 1)
                .update();
    }

    private void checkRateLimit(Long currentUserId, String clientIp) {
        int count = aliyunOssProperties.getPostImageUploadRateLimitCount();
        int windowSeconds = aliyunOssProperties.getPostImageUploadRateLimitWindowSeconds();
        if (count <= 0 || windowSeconds <= 0) {
            return;
        }
        checkCounter("forum:post-image:rate:user:" + currentUserId, count, Duration.ofSeconds(windowSeconds), "上传过于频繁，请稍后再试");
        if (StringUtils.hasText(clientIp)) {
            checkCounter("forum:post-image:rate:ip:" + clientIp, Math.max(count * 2, count), Duration.ofSeconds(windowSeconds), "当前网络上传过于频繁，请稍后再试");
        }
    }

    private void checkDailyLimit(Long currentUserId) {
        int limit = aliyunOssProperties.getPostImageDailyLimit();
        if (limit <= 0) {
            return;
        }
        String key = "forum:post-image:daily:" + currentUserId + ":" + LocalDate.now();
        String currentValue = stringRedisTemplate.opsForValue().get(key);
        long currentCount = currentValue == null ? 0L : Long.parseLong(currentValue);
        if (currentCount >= limit) {
            throw new BusinessException("今日上传图片数量已达上限");
        }
    }

    private void increaseDailyCount(Long currentUserId) {
        int limit = aliyunOssProperties.getPostImageDailyLimit();
        if (limit <= 0) {
            return;
        }
        String key = "forum:post-image:daily:" + currentUserId + ":" + LocalDate.now();
        Long currentValue = stringRedisTemplate.opsForValue().increment(key);
        if (currentValue != null && currentValue == 1L) {
            LocalDateTime tomorrow = LocalDate.now().plusDays(1).atStartOfDay();
            long ttlSeconds = Duration.between(LocalDateTime.now(), tomorrow).getSeconds();
            stringRedisTemplate.expire(key, ttlSeconds, TimeUnit.SECONDS);
        }
    }

    private void checkCounter(String key, int maxCount, Duration ttl, String errorMessage) {
        Long currentValue = stringRedisTemplate.opsForValue().increment(key);
        if (currentValue != null && currentValue == 1L) {
            stringRedisTemplate.expire(key, ttl);
        }
        if (currentValue != null && currentValue > maxCount) {
            throw new BusinessException(errorMessage);
        }
    }
}
