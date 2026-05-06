package com.example.collegefreshmanhelper.user.service;

import org.springframework.web.multipart.MultipartFile;

public interface AvatarStorageService {

    /**
     * 上传用户头像到对象存储并返回可直接访问的头像地址。
     */
    String uploadAvatar(Long userId, MultipartFile avatarFile);

    /**
     * 删除当前系统管理的旧头像文件。
     * 仅当头像 URL 明确属于当前 OSS 配置时才会执行删除，避免误删外部资源。
     */
    void deleteManagedAvatarQuietly(String avatarUrl);
}
