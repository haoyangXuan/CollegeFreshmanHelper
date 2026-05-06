package com.example.collegefreshmanhelper.forum.service.impl;

import com.example.collegefreshmanhelper.common.exception.BusinessException;
import com.example.collegefreshmanhelper.forum.service.PostImageStorageService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
@ConditionalOnMissingBean(PostImageStorageService.class)
public class DisabledPostImageStorageServiceImpl implements PostImageStorageService {

    @Override
    public UploadResult uploadTempImage(Long userId, MultipartFile imageFile) {
        throw new BusinessException("OSS 帖子图片上传未启用，请先完成 storage.aliyun.oss 配置");
    }

    @Override
    public PromoteResult promoteTempImage(Long userId, String tempObjectKey) {
        throw new BusinessException("OSS 帖子图片上传未启用，请先完成 storage.aliyun.oss 配置");
    }

    @Override
    public void deleteObjectQuietly(String objectKey) {
    }
}
