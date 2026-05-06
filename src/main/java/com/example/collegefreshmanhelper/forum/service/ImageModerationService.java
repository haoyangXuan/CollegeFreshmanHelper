package com.example.collegefreshmanhelper.forum.service;

import com.example.collegefreshmanhelper.forum.vo.ImageModerationResult;

public interface ImageModerationService {

    boolean isAvailable();

    ImageModerationResult moderatePostImage(String bucketName, String objectKey, String regionId);
}
