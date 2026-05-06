package com.example.collegefreshmanhelper.forum.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import com.example.collegefreshmanhelper.common.annotation.RateLimit;
import com.example.collegefreshmanhelper.common.enums.RateLimitTarget;
import com.example.collegefreshmanhelper.common.model.ApiResponse;
import com.example.collegefreshmanhelper.common.util.LoginUserContext;
import com.example.collegefreshmanhelper.forum.service.ForumPostImageUploadService;
import com.example.collegefreshmanhelper.forum.vo.ForumPostImageUploadVO;
import com.example.collegefreshmanhelper.system.service.SystemFeatureSwitchService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/posts/images")
public class ForumPostImageController {

    private final ForumPostImageUploadService forumPostImageUploadService;
    private final SystemFeatureSwitchService systemFeatureSwitchService;

    @SaCheckLogin
    @RateLimit(key = "forum:post:image:upload", windowSeconds = 60, maxRequests = 6, target = RateLimitTarget.USER, message = "上传图片过于频繁，请稍后再试")
    @PostMapping(value = "/temp", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<ForumPostImageUploadVO> uploadTempImage(
            @RequestParam("image") MultipartFile imageFile,
            HttpServletRequest request) {
        systemFeatureSwitchService.assertForumEnabled();
        return ApiResponse.success(forumPostImageUploadService.uploadTempImage(
                LoginUserContext.getCurrentUserId(),
                resolveClientIp(request),
                imageFile
        ));
    }

    @SaCheckLogin
    @DeleteMapping("/temp/{uploadId}")
    public ApiResponse<Void> deleteTempImage(@PathVariable Long uploadId) {
        systemFeatureSwitchService.assertForumEnabled();
        forumPostImageUploadService.deleteTempImage(LoginUserContext.getCurrentUserId(), uploadId);
        return ApiResponse.success();
    }

    private String resolveClientIp(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isBlank()) {
            return xForwardedFor.split(",")[0].trim();
        }
        String realIp = request.getHeader("X-Real-IP");
        if (realIp != null && !realIp.isBlank()) {
            return realIp.trim();
        }
        return request.getRemoteAddr();
    }
}
