package com.example.collegefreshmanhelper.forum.service.impl;

import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSException;
import com.aliyun.oss.model.CopyObjectRequest;
import com.aliyun.oss.model.ObjectMetadata;
import com.example.collegefreshmanhelper.common.config.AliyunOssProperties;
import com.example.collegefreshmanhelper.common.exception.BusinessException;
import com.example.collegefreshmanhelper.forum.service.PostImageStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.coobird.thumbnailator.Thumbnails;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnBean(OSS.class)
public class AliyunOssPostImageStorageServiceImpl implements PostImageStorageService {

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of("image/jpeg", "image/png", "image/webp");
    private static final long COMPRESS_TRIGGER_BYTES = 1_500_000L;
    private static final int MAX_DIMENSION = 1920;

    private final OSS ossClient;
    private final AliyunOssProperties properties;

    @Override
    public UploadResult uploadTempImage(Long userId, MultipartFile imageFile) {
        validateImageFile(imageFile);
        String objectKey = buildTempObjectKey(userId, imageFile);
        UploadPayload uploadPayload = prepareUploadPayload(imageFile);
        ObjectMetadata metadata = new ObjectMetadata();
        metadata.setContentLength(uploadPayload.fileSize());
        metadata.setContentType(uploadPayload.contentType());
        try (InputStream inputStream = new ByteArrayInputStream(uploadPayload.bytes())) {
            ossClient.putObject(properties.getBucketName(), objectKey, inputStream, metadata);
            return new UploadResult(
                    buildPublicUrl(objectKey),
                    objectKey,
                    uploadPayload.contentType(),
                    uploadPayload.fileSize(),
                    uploadPayload.width(),
                    uploadPayload.height()
            );
        } catch (OSSException exception) {
            log.warn("Failed to upload temp post image to OSS, code={}, message={}", exception.getErrorCode(), exception.getMessage());
            throw new BusinessException("上传帖子图片到 OSS 失败");
        } catch (Exception exception) {
            log.warn("Unexpected post image upload error", exception);
            throw new BusinessException("上传帖子图片失败，请稍后重试");
        }
    }

    @Override
    public PromoteResult promoteTempImage(Long userId, String tempObjectKey) {
        if (!StringUtils.hasText(tempObjectKey)) {
            throw new BusinessException("图片对象不存在");
        }
        String finalObjectKey = buildPublishedObjectKey(userId, tempObjectKey);
        try {
            CopyObjectRequest request = new CopyObjectRequest(properties.getBucketName(), tempObjectKey, properties.getBucketName(), finalObjectKey);
            ossClient.copyObject(request);
            return new PromoteResult(buildPublicUrl(finalObjectKey), finalObjectKey);
        } catch (OSSException exception) {
            log.warn("Failed to promote temp post image, code={}, message={}", exception.getErrorCode(), exception.getMessage());
            throw new BusinessException("移动帖子图片到正式目录失败");
        } catch (Exception exception) {
            log.warn("Unexpected post image promote error", exception);
            throw new BusinessException("处理帖子图片失败，请稍后重试");
        }
    }

    @Override
    public void deleteObjectQuietly(String objectKey) {
        if (!StringUtils.hasText(objectKey)) {
            return;
        }
        try {
            ossClient.deleteObject(properties.getBucketName(), objectKey);
        } catch (Exception exception) {
            log.warn("Failed to delete OSS object, objectKey={}", objectKey, exception);
        }
    }

    private void validateImageFile(MultipartFile imageFile) {
        if (imageFile == null || imageFile.isEmpty()) {
            throw new BusinessException("请选择图片文件");
        }
        if (imageFile.getSize() > properties.getPostImageMaxSizeBytes()) {
            throw new BusinessException("单张图片不能超过 5MB");
        }
        String contentType = imageFile.getContentType();
        if (!StringUtils.hasText(contentType) || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new BusinessException("帖子图片仅支持 JPG、PNG、WEBP 格式");
        }
        if (!StringUtils.hasText(properties.getBucketName())
                || !StringUtils.hasText(properties.getEndpoint())
                || !StringUtils.hasText(properties.getAccessKeyId())
                || !StringUtils.hasText(properties.getAccessKeySecret())) {
            throw new BusinessException("OSS 配置不完整，无法上传帖子图片");
        }
    }

    /**
     * 上传前再次做一次服务端压缩兜底，防止前端压缩被绕过或原图分辨率过高导致上传与审核耗时过长。
     */
    private UploadPayload prepareUploadPayload(MultipartFile imageFile) {
        try {
            byte[] originalBytes = imageFile.getBytes();
            String contentType = normalizeContentType(imageFile.getContentType());
            BufferedImage originalImage = readBufferedImage(contentType, originalBytes);
            if (originalImage == null) {
                return new UploadPayload(originalBytes, contentType, originalBytes.length, null, null);
            }
            int originalWidth = originalImage.getWidth();
            int originalHeight = originalImage.getHeight();
            if (!shouldCompress(contentType, originalBytes.length, originalWidth, originalHeight)) {
                return new UploadPayload(originalBytes, contentType, originalBytes.length, originalWidth, originalHeight);
            }

            double scale = Math.min(1D, (double) MAX_DIMENSION / Math.max(originalWidth, originalHeight));
            int targetWidth = Math.max(1, (int) Math.round(originalWidth * scale));
            int targetHeight = Math.max(1, (int) Math.round(originalHeight * scale));
            String outputFormat = toOutputFormat(contentType);

            byte[] compressedBytes = contentType.equals("image/jpeg")
                    ? compressJpeg(originalImage, targetWidth, targetHeight)
                    : compressLosslessImage(originalImage, targetWidth, targetHeight, outputFormat);
            if (compressedBytes.length >= originalBytes.length && scale >= 1D) {
                return new UploadPayload(originalBytes, contentType, originalBytes.length, originalWidth, originalHeight);
            }
            return new UploadPayload(compressedBytes, contentType, compressedBytes.length, targetWidth, targetHeight);
        } catch (IOException exception) {
            throw new BusinessException("读取图片文件失败");
        }
    }

    private BufferedImage readBufferedImage(String contentType, byte[] bytes) throws IOException {
        if ("image/webp".equals(contentType)) {
            return null;
        }
        try (ByteArrayInputStream inputStream = new ByteArrayInputStream(bytes)) {
            return ImageIO.read(inputStream);
        }
    }

    private boolean shouldCompress(String contentType, long fileSize, int width, int height) {
        if ("image/webp".equals(contentType)) {
            return false;
        }
        return fileSize > COMPRESS_TRIGGER_BYTES || Math.max(width, height) > MAX_DIMENSION;
    }

    private byte[] compressJpeg(BufferedImage sourceImage, int width, int height) throws IOException {
        for (double quality : new double[]{0.82D, 0.74D, 0.66D}) {
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            Thumbnails.of(sourceImage)
                    .size(width, height)
                    .outputFormat("jpg")
                    .outputQuality(quality)
                    .toOutputStream(outputStream);
            byte[] bytes = outputStream.toByteArray();
            if (bytes.length <= COMPRESS_TRIGGER_BYTES) {
                return bytes;
            }
            if (quality == 0.66D) {
                return bytes;
            }
        }
        throw new IllegalStateException("JPEG 压缩失败");
    }

    private byte[] compressLosslessImage(BufferedImage sourceImage, int width, int height, String outputFormat) throws IOException {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        Thumbnails.of(sourceImage)
                .size(width, height)
                .outputFormat(outputFormat)
                .toOutputStream(outputStream);
        return outputStream.toByteArray();
    }

    private String normalizeContentType(String contentType) {
        if ("image/png".equalsIgnoreCase(contentType)) {
            return "image/png";
        }
        if ("image/webp".equalsIgnoreCase(contentType)) {
            return "image/webp";
        }
        return "image/jpeg";
    }

    private String toOutputFormat(String contentType) {
        if ("image/png".equals(contentType)) {
            return "png";
        }
        return "jpg";
    }

    private String buildTempObjectKey(Long userId, MultipartFile imageFile) {
        return buildObjectKey(properties.getPostImageTempPrefix(), userId, imageFile);
    }

    private String buildPublishedObjectKey(Long userId, String tempObjectKey) {
        String extension = tempObjectKey.contains(".") ? tempObjectKey.substring(tempObjectKey.lastIndexOf('.') + 1) : "jpg";
        return buildObjectKey(properties.getPostImagePublishedPrefix(), userId, extension);
    }

    private String buildObjectKey(String prefix, Long userId, MultipartFile imageFile) {
        String extension = resolveExtension(imageFile.getOriginalFilename(), imageFile.getContentType());
        return buildObjectKey(prefix, userId, extension);
    }

    private String buildObjectKey(String prefix, Long userId, String extension) {
        LocalDate today = LocalDate.now();
        return String.format(
                "%s/%s/%02d/u%s-%s.%s",
                trimSlashes(prefix),
                today.getYear(),
                today.getMonthValue(),
                userId,
                UUID.randomUUID().toString().replace("-", ""),
                extension
        );
    }

    private String resolveExtension(String originalFilename, String contentType) {
        if (StringUtils.hasText(originalFilename) && originalFilename.contains(".")) {
            String suffix = originalFilename.substring(originalFilename.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
            if (StringUtils.hasText(suffix)) {
                return suffix;
            }
        }
        if ("image/png".equalsIgnoreCase(contentType)) {
            return "png";
        }
        if ("image/webp".equalsIgnoreCase(contentType)) {
            return "webp";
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

    private record UploadPayload(byte[] bytes, String contentType, long fileSize, Integer width, Integer height) {
    }
}
