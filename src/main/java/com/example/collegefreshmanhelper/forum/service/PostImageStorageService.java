package com.example.collegefreshmanhelper.forum.service;

import org.springframework.web.multipart.MultipartFile;

public interface PostImageStorageService {

    UploadResult uploadTempImage(Long userId, MultipartFile imageFile);

    PromoteResult promoteTempImage(Long userId, String tempObjectKey);

    void deleteObjectQuietly(String objectKey);

    record UploadResult(String imageUrl, String objectKey, String contentType, long fileSize, Integer width, Integer height) {
    }

    record PromoteResult(String imageUrl, String objectKey) {
    }
}
