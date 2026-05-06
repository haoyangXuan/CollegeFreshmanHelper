package com.example.collegefreshmanhelper.forum.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import com.example.collegefreshmanhelper.common.annotation.RateLimit;
import com.example.collegefreshmanhelper.common.enums.RateLimitTarget;
import com.example.collegefreshmanhelper.common.model.ApiResponse;
import com.example.collegefreshmanhelper.common.util.LoginUserContext;
import com.example.collegefreshmanhelper.forum.dto.ForumReplyCreateRequest;
import com.example.collegefreshmanhelper.forum.entity.ForumReply;
import com.example.collegefreshmanhelper.forum.service.ForumLikeService;
import com.example.collegefreshmanhelper.forum.service.ForumReplyService;
import com.example.collegefreshmanhelper.forum.vo.ForumReplyThreadVO;
import com.example.collegefreshmanhelper.forum.vo.LikeToggleVO;
import com.example.collegefreshmanhelper.system.service.SystemFeatureSwitchService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/posts/{postId}/replies")
public class ForumReplyController {

    private final ForumReplyService forumReplyService;
    private final ForumLikeService forumLikeService;
    private final SystemFeatureSwitchService systemFeatureSwitchService;

    @SaCheckLogin
    @RateLimit(key = "forum:reply:create", windowSeconds = 60, maxRequests = 8, target = RateLimitTarget.USER, message = "回复过于频繁，请稍后再试")
    @PostMapping
    public ApiResponse<ForumReply> createReply(
            @PathVariable Long postId,
            @Valid @RequestBody ForumReplyCreateRequest request) {
        systemFeatureSwitchService.assertForumEnabled();
        return ApiResponse.success(forumReplyService.createReply(postId, LoginUserContext.getCurrentUserId(), request));
    }

    @SaCheckLogin
    @DeleteMapping("/{replyId}")
    public ApiResponse<Void> deleteReply(
            @PathVariable Long postId,
            @PathVariable Long replyId) {
        systemFeatureSwitchService.assertForumEnabled();
        forumReplyService.deleteOwnReply(postId, LoginUserContext.getCurrentUserId(), replyId);
        return ApiResponse.success();
    }

    @RateLimit(key = "forum:reply:list", windowSeconds = 10, maxRequests = 40, target = RateLimitTarget.AUTO, message = "浏览过于频繁，请稍后再试")
    @GetMapping
    public ApiResponse<List<ForumReplyThreadVO>> listReplies(@PathVariable Long postId) {
        systemFeatureSwitchService.assertForumEnabled();
        return ApiResponse.success(forumReplyService.listPublishedRepliesByPostId(postId, LoginUserContext.getCurrentUserIdOrNull()));
    }

    @SaCheckLogin
    @RateLimit(key = "forum:reply:like", windowSeconds = 10, maxRequests = 20, target = RateLimitTarget.USER, message = "点赞操作过于频繁，请稍后再试")
    @PostMapping("/{replyId}/like")
    public ApiResponse<LikeToggleVO> likeReply(@PathVariable Long replyId) {
        systemFeatureSwitchService.assertForumEnabled();
        return ApiResponse.success(forumLikeService.likeReply(replyId, LoginUserContext.getCurrentUserId()));
    }

    @SaCheckLogin
    @RateLimit(key = "forum:reply:like", windowSeconds = 10, maxRequests = 20, target = RateLimitTarget.USER, message = "点赞操作过于频繁，请稍后再试")
    @DeleteMapping("/{replyId}/like")
    public ApiResponse<LikeToggleVO> unlikeReply(@PathVariable Long replyId) {
        systemFeatureSwitchService.assertForumEnabled();
        return ApiResponse.success(forumLikeService.unlikeReply(replyId, LoginUserContext.getCurrentUserId()));
    }
}
