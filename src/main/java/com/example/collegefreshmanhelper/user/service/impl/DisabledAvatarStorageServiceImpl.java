package com.example.collegefreshmanhelper.user.service.impl;

import com.example.collegefreshmanhelper.common.exception.BusinessException;
import com.example.collegefreshmanhelper.user.service.AvatarStorageService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
@ConditionalOnMissingBean(AvatarStorageService.class)
public class DisabledAvatarStorageServiceImpl implements AvatarStorageService {

    @Override
    public String uploadAvatar(Long userId, MultipartFile avatarFile) {
        throw new BusinessException("OSS 头像上传未启用，请先完成 storage.aliyun.oss 配置");
    }

    @Override
    public void deleteManagedAvatarQuietly(String avatarUrl) {
    }
}
