package com.example.collegefreshmanhelper.forum.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import com.example.collegefreshmanhelper.common.annotation.RateLimit;
import com.example.collegefreshmanhelper.common.enums.RateLimitTarget;
import com.example.collegefreshmanhelper.common.model.ApiResponse;
import com.example.collegefreshmanhelper.common.model.PageResult;
import com.example.collegefreshmanhelper.common.util.LoginUserContext;
import com.example.collegefreshmanhelper.forum.dto.ForumPostCreateRequest;
import com.example.collegefreshmanhelper.forum.entity.ForumPost;
import com.example.collegefreshmanhelper.forum.service.ForumLikeService;
import com.example.collegefreshmanhelper.forum.service.ForumPostService;
import com.example.collegefreshmanhelper.forum.vo.ForumPostDetailVO;
import com.example.collegefreshmanhelper.forum.vo.ForumPostSummaryVO;
import com.example.collegefreshmanhelper.forum.vo.LikeToggleVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/posts")
public class ForumPostController {

    private final ForumPostService forumPostService;
    private final ForumLikeService forumLikeService;

    @SaCheckLogin
    @RateLimit(key = "forum:post:create", windowSeconds = 60, maxRequests = 3, target = RateLimitTarget.USER, message = "发帖过于频繁，请稍后再试")
    @PostMapping
    public ApiResponse<ForumPost> createPost(@Valid @RequestBody ForumPostCreateRequest request) {
        return ApiResponse.success(forumPostService.createPost(LoginUserContext.getCurrentUserId(), request));
    }

    @SaCheckLogin
    @DeleteMapping("/{postId}")
    public ApiResponse<Void> deletePost(@PathVariable Long postId) {
        forumPostService.deleteOwnPost(LoginUserContext.getCurrentUserId(), postId);
        return ApiResponse.success();
    }

    @RateLimit(key = "forum:post:detail", windowSeconds = 10, maxRequests = 40, target = RateLimitTarget.AUTO, message = "浏览过于频繁，请稍后再试")
    @GetMapping("/{postId}")
    public ApiResponse<ForumPostDetailVO> getPostDetail(
            @PathVariable Long postId,
            @RequestParam(defaultValue = "true") boolean incrementView) {
        return ApiResponse.success(forumPostService.getPostDetail(postId, incrementView, LoginUserContext.getCurrentUserIdOrNull()));
    }

    @RateLimit(key = "forum:post:page", windowSeconds = 10, maxRequests = 30, target = RateLimitTarget.AUTO, message = "浏览过于频繁，请稍后再试")
    @GetMapping("/page")
    public ApiResponse<PageResult<ForumPostSummaryVO>> pagePublishedPosts(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize,
            @RequestParam(defaultValue = "latest") String sortType,
            @RequestParam(required = false) String tag) {
        return ApiResponse.success(PageResult.of(forumPostService.pagePublishedPosts(pageNum, pageSize, sortType, tag, LoginUserContext.getCurrentUserIdOrNull())));
    }

    @SaCheckLogin
    @RateLimit(key = "forum:post:like", windowSeconds = 10, maxRequests = 20, target = RateLimitTarget.USER, message = "点赞操作过于频繁，请稍后再试")
    @PostMapping("/{postId}/like")
    public ApiResponse<LikeToggleVO> likePost(@PathVariable Long postId) {
        return ApiResponse.success(forumLikeService.likePost(postId, LoginUserContext.getCurrentUserId()));
    }

    @SaCheckLogin
    @RateLimit(key = "forum:post:like", windowSeconds = 10, maxRequests = 20, target = RateLimitTarget.USER, message = "点赞操作过于频繁，请稍后再试")
    @DeleteMapping("/{postId}/like")
    public ApiResponse<LikeToggleVO> unlikePost(@PathVariable Long postId) {
        return ApiResponse.success(forumLikeService.unlikePost(postId, LoginUserContext.getCurrentUserId()));
    }
}
