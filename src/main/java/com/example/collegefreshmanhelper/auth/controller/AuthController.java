package com.example.collegefreshmanhelper.auth.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import com.example.collegefreshmanhelper.auth.dto.LoginRequest;
import com.example.collegefreshmanhelper.auth.dto.RegisterRequest;
import com.example.collegefreshmanhelper.auth.dto.SendRegisterCodeRequest;
import com.example.collegefreshmanhelper.auth.service.AuthService;
import com.example.collegefreshmanhelper.auth.vo.LoginVO;
import com.example.collegefreshmanhelper.common.annotation.RateLimit;
import com.example.collegefreshmanhelper.common.enums.RateLimitTarget;
import com.example.collegefreshmanhelper.common.model.ApiResponse;
import com.example.collegefreshmanhelper.user.entity.SysUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    /**
     * 发送注册邮箱验证码。
     */
    @RateLimit(key = "auth:register:code", windowSeconds = 60, maxRequests = 5, target = RateLimitTarget.IP, message = "验证码发送过于频繁，请稍后再试")
    @PostMapping("/register/code")
    public ApiResponse<Void> sendRegisterCode(@Valid @RequestBody SendRegisterCodeRequest request) {
        authService.sendRegisterCode(request);
        return ApiResponse.success();
    }

    /**
     * 使用邮箱验证码完成注册。
     */
    @RateLimit(key = "auth:register", windowSeconds = 600, maxRequests = 5, target = RateLimitTarget.IP, message = "注册过于频繁，请 10 分钟后再试")
    @PostMapping("/register")
    public ApiResponse<SysUser> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.success(authService.register(request));
    }

    @RateLimit(key = "auth:login", windowSeconds = 60, maxRequests = 10, target = RateLimitTarget.IP, message = "登录尝试过于频繁，请 1 分钟后再试")
    @PostMapping("/login")
    public ApiResponse<LoginVO> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.success(authService.login(request));
    }

    @SaCheckLogin
    @GetMapping("/me")
    public ApiResponse<SysUser> me() {
        return ApiResponse.success(authService.getCurrentUser());
    }

    @SaCheckLogin
    @PostMapping("/logout")
    public ApiResponse<Void> logout() {
        authService.logout();
        return ApiResponse.success();
    }
}
