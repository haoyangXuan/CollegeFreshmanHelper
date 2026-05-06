package com.example.collegefreshmanhelper.forum.task;

import com.example.collegefreshmanhelper.common.config.AliyunOssProperties;
import com.example.collegefreshmanhelper.forum.service.ForumPostImageUploadService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ForumPostImageCleanupTask {

    private final ForumPostImageUploadService forumPostImageUploadService;
    private final AliyunOssProperties aliyunOssProperties;

    /**
     * 定时清理未绑定帖子的临时图片，控制 OSS 存储成本并回收失败发帖留下的无主文件。
     */
    @Scheduled(cron = "${storage.aliyun.oss.post-image-cleanup-cron:0 0 * * * ?}")
    public void cleanupExpiredTempImages() {
        if (!aliyunOssProperties.isEnabled()) {
            return;
        }
        try {
            forumPostImageUploadService.cleanupExpiredTempImages();
        } catch (Exception exception) {
            log.warn("Failed to cleanup expired temp post images", exception);
        }
    }
}
