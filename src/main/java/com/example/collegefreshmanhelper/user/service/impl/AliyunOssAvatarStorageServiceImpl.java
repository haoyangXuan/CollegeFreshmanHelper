package com.example.collegefreshmanhelper.user.service.impl;

import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSException;
import com.aliyun.oss.model.ObjectMetadata;
import com.example.collegefreshmanhelper.common.config.AliyunOssProperties;
import com.example.collegefreshmanhelper.common.exception.BusinessException;
import com.example.collegefreshmanhelper.user.service.AvatarStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Locale;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnBean(OSS.class)
public class AliyunOssAvatarStorageServiceImpl implements AvatarStorageService {

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg",
            "image/png",
            "image/webp",
            "image/gif"
    );

    private final OSS ossClient;
    private final AliyunOssProperties properties;

    @Override
    public String uploadAvatar(Long userId, MultipartFile avatarFile) {
        validateUploadRequest(avatarFile);
        String objectKey = buildAvatarObjectKey(userId, avatarFile);
        ObjectMetadata metadata = new ObjectMetadata();
        metadata.setContentLength(avatarFile.getSize());
        metadata.setContentType(avatarFile.getContentType());

        try (InputStream inputStream = avatarFile.getInputStream()) {
            ossClient.putObject(properties.getBucketName(), objectKey, inputStream, metadata);
            return buildPublicUrl(objectKey);
        } catch (IOException exception) {
            throw new BusinessException("读取头像文件失败");
        } catch (OSSException exception) {
            log.warn("Failed to upload avatar to OSS, code={}, message={}", exception.getErrorCode(), exception.getMessage());
            throw new BusinessException("上传头像到 OSS 失败");
        } catch (Exception exception) {
            log.warn("Unexpected avatar upload error", exception);
            throw new BusinessException("头像上传失败，请稍后重试");
        }
    }

    @Override
    public void deleteManagedAvatarQuietly(String avatarUrl) {
        String objectKey = resolveManagedObjectKey(avatarUrl);
        if (!StringUtils.hasText(objectKey)) {
            return;
        }
        try {
            ossClient.deleteObject(properties.getBucketName(), objectKey);
        } catch (Exception exception) {
            // 旧头像删除失败不影响用户主流程，只记录日志以便后续排查与清理。
            log.warn("Failed to delete previous avatar from OSS, url={}", avatarUrl, exception);
        }
    }

    private void validateUploadRequest(MultipartFile avatarFile) {
        if (avatarFile == null || avatarFile.isEmpty()) {
            throw new BusinessException("请选择头像文件");
        }
        if (avatarFile.getSize() > properties.getAvatarMaxSizeBytes()) {
            throw new BusinessException("头像文件不能超过 2MB");
        }
        String contentType = avatarFile.getContentType();
        if (!StringUtils.hasText(contentType) || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new BusinessException("头像仅支持 JPG、PNG、WEBP、GIF 格式");
        }
        List<String> missingFields = new ArrayList<>();
        if (!StringUtils.hasText(properties.getBucketName())) {
            missingFields.add("bucket-name");
        }
        if (!StringUtils.hasText(properties.getEndpoint())) {
            missingFields.add("endpoint");
        }
        if (!StringUtils.hasText(properties.getAccessKeyId())) {
            missingFields.add("access-key-id");
        }
        if (!StringUtils.hasText(properties.getAccessKeySecret())) {
            missingFields.add("access-key-secret");
        }
        if (!missingFields.isEmpty()) {
            throw new BusinessException("OSS 配置不完整，缺少: " + String.join(", ", missingFields));
        }
    }

    /**
     * 统一约定头像对象路径，便于后续做生命周期清理与批量管理。
     */
    private String buildAvatarObjectKey(Long userId, MultipartFile avatarFile) {
        LocalDate today = LocalDate.now();
        String extension = resolveExtension(avatarFile);
        return String.format(
                "%s/%s/%02d/u%s-%s.%s",
                trimSlashes(properties.getAvatarPrefix()),
                today.getYear(),
                today.getMonthValue(),
                userId,
                UUID.randomUUID().toString().replace("-", ""),
                extension
        );
    }

    private String resolveExtension(MultipartFile avatarFile) {
        String originalFilename = avatarFile.getOriginalFilename();
        if (StringUtils.hasText(originalFilename) && originalFilename.contains(".")) {
            String suffix = originalFilename.substring(originalFilename.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
            if (StringUtils.hasText(suffix)) {
                return suffix;
            }
        }
        String contentType = avatarFile.getContentType();
        if ("image/png".equalsIgnoreCase(contentType)) {
            return "png";
        }
        if ("image/webp".equalsIgnoreCase(contentType)) {
            return "webp";
        }
        if ("image/gif".equalsIgnoreCase(contentType)) {
            return "gif";
        }
        return "jpg";
    }

    private String buildPublicUrl(String objectKey) {
        String publicUrlBase = properties.getPublicUrlBase();
        if (StringUtils.hasText(publicUrlBase)) {
            return trimTrailingSlash(publicUrlBase) + "/" + objectKey;
        }
        return "https://" + properties.getBucketName() + "." + properties.getEndpoint() + "/" + objectKey;
    }

    private String resolveManagedObjectKey(String avatarUrl) {
        if (!StringUtils.hasText(avatarUrl)) {
            return null;
        }
        String normalizedUrl = avatarUrl.trim();
        String customBase = properties.getPublicUrlBase();
        if (StringUtils.hasText(customBase)) {
            String normalizedBase = trimTrailingSlash(customBase);
            if (normalizedUrl.startsWith(normalizedBase + "/")) {
                return normalizedUrl.substring(normalizedBase.length() + 1);
            }
        }
        String defaultBase = "https://" + properties.getBucketName() + "." + properties.getEndpoint() + "/";
        if (normalizedUrl.startsWith(defaultBase)) {
            return normalizedUrl.substring(defaultBase.length());
        }
        return null;
    }

    private String trimTrailingSlash(String value) {
        return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }

    private String trimSlashes(String value) {
        String result = value == null ? "" : value.trim();
        while (result.startsWith("/")) {
            result = result.substring(1);
        }
        while (result.endsWith("/")) {
            result = result.substring(0, result.length() - 1);
        }
        return result;
    }
}
