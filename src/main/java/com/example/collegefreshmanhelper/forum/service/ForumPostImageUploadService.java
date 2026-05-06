package com.example.collegefreshmanhelper.forum.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.collegefreshmanhelper.forum.entity.ForumPostImageUpload;
import com.example.collegefreshmanhelper.forum.vo.ForumPostImageUploadVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface ForumPostImageUploadService extends IService<ForumPostImageUpload> {

    ForumPostImageUploadVO uploadTempImage(Long currentUserId, String clientIp, MultipartFile imageFile);

    void deleteTempImage(Long currentUserId, Long uploadId);

    List<ForumPostImageUpload> loadBindableUploads(Long currentUserId, List<Long> uploadIds);

    void markUploadsBound(List<Long> uploadIds, Long postId);

    void cleanupExpiredTempImages();
}
