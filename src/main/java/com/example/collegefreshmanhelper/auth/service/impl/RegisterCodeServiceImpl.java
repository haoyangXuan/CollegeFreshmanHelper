package com.example.collegefreshmanhelper.auth.service.impl;

import com.example.collegefreshmanhelper.auth.config.RegisterCodeProperties;
import com.example.collegefreshmanhelper.auth.service.RegisterCodeService;
import com.example.collegefreshmanhelper.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class RegisterCodeServiceImpl implements RegisterCodeService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String CODE_KEY_PREFIX = "auth:register:code:";
    private static final String COOLDOWN_KEY_PREFIX = "auth:register:cooldown:";
    private static final String EMAIL_DAILY_COUNT_KEY_PREFIX = "auth:register:email:daily:";
    private static final String IP_HOURLY_COUNT_KEY_PREFIX = "auth:register:ip:hourly:";
    private static final String EMAIL_BLOCK_KEY_PREFIX = "auth:register:email:block:";
    private static final String IP_BLOCK_KEY_PREFIX = "auth:register:ip:block:";

    private final StringRedisTemplate stringRedisTemplate;
    private final JavaMailSender javaMailSender;
    private final RegisterCodeProperties properties;

    @Override
    public void sendCode(String email, String clientIp) {
        String normalizedEmail = normalizeEmail(email);
        String normalizedClientIp = normalizeClientIp(clientIp);
        ensureMailConfigured();
        enforceSendPolicy(normalizedEmail, normalizedClientIp);

        // 冷却时间单独存储，避免用户短时间内重复轰炸邮箱。
        String cooldownKey = COOLDOWN_KEY_PREFIX + normalizedEmail;
        if (Boolean.TRUE.equals(stringRedisTemplate.hasKey(cooldownKey))) {
            throw new BusinessException("emailCode 请稍后再发送验证码");
        }

        String code = generateCode();
        sendEmail(normalizedEmail, code);

        // 验证码和冷却时间分开存储，便于分别控制有效期与发送频率。
        stringRedisTemplate.opsForValue().set(
                CODE_KEY_PREFIX + normalizedEmail,
                code,
                Duration.ofMinutes(properties.getExpireMinutes())
        );
        stringRedisTemplate.opsForValue().set(
                cooldownKey,
                "1",
                Duration.ofSeconds(properties.getResendCooldownSeconds())
        );
    }

    @Override
    public void verifyCode(String email, String code) {
        String normalizedEmail = normalizeEmail(email);
        String normalizedCode = String.valueOf(code == null ? "" : code).trim();
        String cachedCode = stringRedisTemplate.opsForValue().get(CODE_KEY_PREFIX + normalizedEmail);
        if (cachedCode == null || cachedCode.isBlank()) {
            throw new BusinessException("emailCode 验证码已过期，请重新获取");
        }
        if (!Objects.equals(cachedCode, normalizedCode)) {
            throw new BusinessException("emailCode 邮箱验证码错误");
        }
    }

    @Override
    public void clearCode(String email) {
        stringRedisTemplate.delete(CODE_KEY_PREFIX + normalizeEmail(email));
    }

    /**
     * 发送前执行三层限制：
     * 1. 单邮箱冷却；
     * 2. 单邮箱日限额；
     * 3. 单 IP 小时限额。
     *
     * <p>邮箱日限额或 IP 小时限额一旦超出，直接封禁 24 小时，
     * 避免脚本持续消耗邮件配额。
     */
    private void enforceSendPolicy(String email, String clientIp) {
        String emailBlockKey = EMAIL_BLOCK_KEY_PREFIX + email;
        if (Boolean.TRUE.equals(stringRedisTemplate.hasKey(emailBlockKey))) {
            throw new BusinessException("emailCode 该邮箱发送过于频繁，24 小时后再试");
        }

        String ipBlockKey = IP_BLOCK_KEY_PREFIX + clientIp;
        if (Boolean.TRUE.equals(stringRedisTemplate.hasKey(ipBlockKey))) {
            throw new BusinessException("emailCode 当前网络发送过于频繁，24 小时后再试");
        }

        long emailDailyCount = increaseCounter(
                EMAIL_DAILY_COUNT_KEY_PREFIX + email + ":" + currentDateToken(),
                Duration.ofDays(1)
        );
        if (emailDailyCount > properties.getEmailDailyLimit()) {
            blockKey(emailBlockKey);
            throw new BusinessException("emailCode 该邮箱今日验证码发送次数已达上限，请 24 小时后再试");
        }

        long ipHourlyCount = increaseCounter(
                IP_HOURLY_COUNT_KEY_PREFIX + clientIp + ":" + currentHourToken(),
                Duration.ofHours(1)
        );
        if (ipHourlyCount > properties.getIpHourlyLimit()) {
            blockKey(ipBlockKey);
            throw new BusinessException("emailCode 当前网络发送次数过多，请 24 小时后再试");
        }
    }

    /**
     * 计数器首次出现时附带过期时间，后续窗口内只递增不刷新 TTL，
     * 这样可以自然形成“按日”和“按小时”的固定窗口。
     */
    private long increaseCounter(String key, Duration ttl) {
        Long count = stringRedisTemplate.opsForValue().increment(key);
        if (Long.valueOf(1L).equals(count)) {
            stringRedisTemplate.expire(key, ttl);
        }
        return count == null ? 0L : count;
    }

    private void blockKey(String key) {
        stringRedisTemplate.opsForValue().set(key, "1", Duration.ofHours(properties.getBlockHours()));
    }

    private void ensureMailConfigured() {
        if (!(javaMailSender instanceof JavaMailSenderImpl sender)) {
            return;
        }
        if (sender.getHost() == null || sender.getHost().isBlank()) {
            throw new BusinessException("邮箱服务未配置，暂时无法发送验证码");
        }
    }

    private void sendEmail(String email, String code) {
        try {
            MimeMessage message = javaMailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, StandardCharsets.UTF_8.name());
            String from = properties.getFromAddress();
            if (from != null && !from.isBlank()) {
                helper.setFrom(from.trim());
            }
            helper.setTo(email);
            helper.setSubject(properties.getSubject());
            helper.setText(buildHtml(code), true);
            javaMailSender.send(message);
        } catch (MailAuthenticationException exception) {
            throw new BusinessException("邮箱服务认证失败，请检查发件配置");
        } catch (MailException | jakarta.mail.MessagingException exception) {
            throw new BusinessException("发送邮箱验证码失败，请稍后重试");
        }
    }

    private String buildHtml(String code) {
        return """
                <div style="font-family:Arial,'PingFang SC','Microsoft YaHei',sans-serif;color:#1f2937;line-height:1.7">
                  <div style="font-size:18px;font-weight:700;margin-bottom:12px">河北工程大学新生入学帮助系统（个人学习使用，非官方）</div>
                  <div>你的注册验证码为：</div>
                  <div style="margin:16px 0;font-size:28px;font-weight:700;letter-spacing:6px;color:#8b261e;">%s</div>
                  <div>验证码 %d 分钟内有效，请勿泄露给他人。</div>
                </div>
                """.formatted(code, properties.getExpireMinutes());
    }

    private String generateCode() {
        int value = RANDOM.nextInt(1_000_000);
        return String.format("%06d", value);
    }

    private String normalizeEmail(String email) {
        return String.valueOf(email == null ? "" : email).trim().toLowerCase();
    }

    private String normalizeClientIp(String clientIp) {
        String normalized = String.valueOf(clientIp == null ? "" : clientIp).trim();
        return normalized.isBlank() ? "unknown" : normalized;
    }

    private String currentDateToken() {
        return java.time.LocalDate.now().toString();
    }

    private String currentHourToken() {
        return java.time.LocalDateTime.now().withMinute(0).withSecond(0).withNano(0).toString();
    }
}
