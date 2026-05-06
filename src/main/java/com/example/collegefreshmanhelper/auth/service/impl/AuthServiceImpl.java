package com.example.collegefreshmanhelper.auth.service.impl;

import cn.dev33.satoken.SaManager;
import cn.dev33.satoken.stp.StpUtil;
import com.example.collegefreshmanhelper.auth.dto.LoginRequest;
import com.example.collegefreshmanhelper.auth.dto.RegisterRequest;
import com.example.collegefreshmanhelper.auth.dto.SendRegisterCodeRequest;
import com.example.collegefreshmanhelper.auth.service.RegisterCodeService;
import com.example.collegefreshmanhelper.auth.service.AuthService;
import com.example.collegefreshmanhelper.auth.vo.LoginVO;
import com.example.collegefreshmanhelper.common.exception.BusinessException;
import com.example.collegefreshmanhelper.common.util.ClientIpUtil;
import com.example.collegefreshmanhelper.common.util.LoginUserContext;
import com.example.collegefreshmanhelper.user.entity.SysUser;
import com.example.collegefreshmanhelper.user.entity.UserStats;
import com.example.collegefreshmanhelper.user.service.UserService;
import com.example.collegefreshmanhelper.user.service.UserStatsService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserService userService;
    private final UserStatsService userStatsService;
    private final PasswordEncoder passwordEncoder;
    private final RegisterCodeService registerCodeService;
    private final HttpServletRequest httpServletRequest;

    @Override
    public void sendRegisterCode(SendRegisterCodeRequest request) {
        String email = normalizeEmail(request.getEmail());
        if (userService.findByEmail(email) != null) {
            throw new BusinessException("email 邮箱已被注册");
        }
        registerCodeService.sendCode(email, ClientIpUtil.resolveClientIp(httpServletRequest));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SysUser register(RegisterRequest request) {
        validateRole(request.getRole());

        String email = normalizeEmail(request.getEmail());
        String nickname = request.getNickname().trim();

        // 邮箱作为唯一登录标识，注册前先拦住重复邮箱。
        if (userService.findByEmail(email) != null) {
            throw new BusinessException("email 邮箱已被注册");
        }

        // 验证码通过后才创建账号，并将邮箱标记为已验证。
        registerCodeService.verifyCode(email, request.getEmailCode());

        SysUser user = new SysUser();
        // 兼容现有数据结构与后台查询逻辑，username 暂时同步保存为邮箱。
        user.setUsername(email);
        user.setEmail(email);
        user.setEmailVerified(1);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setNickname(nickname);
        user.setGender(0);
        user.setRole(request.getRole());
        user.setAdmissionYear(request.getAdmissionYear());
        user.setPoints(0);
        user.setStatus(1);
        user.setDeleted(0);
        userService.save(user);

        UserStats userStats = new UserStats();
        userStats.setUserId(user.getId());
        userStatsService.save(userStats);

        // 注册完成后立即清理验证码，避免被重复提交。
        registerCodeService.clearCode(email);

        return user;
    }

    @Override
    public LoginVO login(LoginRequest request) {
        String email = resolveLoginEmail(request);
        SysUser user = userService.findByEmail(email);
        if (user == null || Integer.valueOf(1).equals(user.getDeleted())) {
            throw new BusinessException("邮箱或密码错误");
        }
        if (!Integer.valueOf(1).equals(user.getStatus())) {
            throw new BusinessException("账号已被禁用");
        }
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BusinessException("邮箱或密码错误");
        }

        StpUtil.login(user.getId());
        user.setLastLoginAt(LocalDateTime.now());
        userService.updateById(user);
        return new LoginVO(
                StpUtil.getTokenName(),
                StpUtil.getTokenValue(),
                SaManager.getConfig().getTokenPrefix(),
                user
        );
    }

    @Override
    public SysUser getCurrentUser() {
        return userService.getActiveUserById(LoginUserContext.getCurrentUserId());
    }

    @Override
    public void logout() {
        StpUtil.logout();
    }

    private void validateRole(Integer role) {
        if (!Integer.valueOf(1).equals(role) && !Integer.valueOf(2).equals(role)) {
            throw new BusinessException("role 请选择新生或老生");
        }
    }

    private String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase();
    }

    /**
     * 登录入口已经切到邮箱，但兼容旧客户端仍然可能传 username。
     * 由于历史数据中 username 已同步写为邮箱，因此可以安全回退。
     */
    private String resolveLoginEmail(LoginRequest request) {
        String normalizedEmail = normalizeEmail(request.getEmail());
        if (normalizedEmail != null && !normalizedEmail.isBlank()) {
            return normalizedEmail;
        }
        String legacyUsername = normalizeEmail(request.getUsername());
        if (legacyUsername != null && !legacyUsername.isBlank()) {
            return legacyUsername;
        }
        throw new BusinessException("email 请输入邮箱");
    }
}
