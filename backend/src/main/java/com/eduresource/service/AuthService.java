package com.eduresource.service;

import com.eduresource.exception.BusinessException;
import com.eduresource.exception.ErrorCode;
import com.eduresource.model.dto.ForgotPasswordRequest;
import com.eduresource.model.dto.LoginRequest;
import com.eduresource.model.dto.RegisterRequest;
import com.eduresource.model.dto.ResetPasswordRequest;
import com.eduresource.model.entity.PasswordResetToken;
import com.eduresource.model.entity.SysUser;
import com.eduresource.model.enums.UserRole;
import com.eduresource.model.vo.LoginVO;
import com.eduresource.repository.PasswordResetTokenRepository;
import com.eduresource.repository.SysUserRepository;
import com.eduresource.security.JwtTokenProvider;
import com.eduresource.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final SysUserRepository sysUserRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final SecurityUtils securityUtils;

    @Value("${password-reset.token-expiration:86400000}")
    private long tokenExpirationMs;

    @Value("${password-reset.secret-key:PasswordResetSecretKey2026}")
    private String resetSecretKey;

    public LoginVO login(LoginRequest request) {
        SysUser user = sysUserRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new BusinessException(ErrorCode.LOGIN_FAILED));

        if (!user.getEnabled()) {
            throw new BusinessException(ErrorCode.LOGIN_FAILED);
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(ErrorCode.LOGIN_FAILED);
        }

        String token = jwtTokenProvider.generateToken(user.getId(), user.getUsername(), user.getRole().name());

        LoginVO vo = new LoginVO();
        vo.setToken(token);
        vo.setUserId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setRole(user.getRole().name());
        vo.setAvatar(user.getAvatar());
        return vo;
    }

    @Transactional
    public LoginVO register(RegisterRequest request) {
        if (sysUserRepository.existsByUsername(request.getUsername())) {
            throw new BusinessException(ErrorCode.USERNAME_ALREADY_EXISTS);
        }
        if (sysUserRepository.existsByEmail(request.getEmail())) {
            throw new BusinessException(ErrorCode.EMAIL_ALREADY_REGISTERED);
        }

        validatePasswordStrength(request.getPassword());

        UserRole role;
        try {
            role = UserRole.valueOf(request.getRole().toUpperCase());
        } catch (IllegalArgumentException e) {
            role = UserRole.STUDENT;
        }
        if (role != UserRole.STUDENT && role != UserRole.TEACHER) {
            role = UserRole.STUDENT;
        }

        SysUser user = SysUser.builder()
                .username(request.getUsername())
                .password(passwordEncoder.encode(request.getPassword()))
                .nickname(request.getNickname() != null ? request.getNickname() : request.getUsername())
                .email(request.getEmail())
                .role(role)
                .enabled(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        user = sysUserRepository.save(user);

        String token = jwtTokenProvider.generateToken(user.getId(), user.getUsername(), user.getRole().name());

        LoginVO vo = new LoginVO();
        vo.setToken(token);
        vo.setUserId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setRole(user.getRole().name());
        vo.setAvatar(user.getAvatar());
        return vo;
    }

    public void forgotPassword(ForgotPasswordRequest request) {
        sysUserRepository.findByEmail(request.getEmail()).ifPresent(user -> {
            String rawToken = generateRandomToken();
            String tokenHash = hashToken(rawToken);

            PasswordResetToken resetToken = PasswordResetToken.builder()
                    .userId(user.getId())
                    .tokenHash(tokenHash)
                    .used(false)
                    .expiresAt(LocalDateTime.now().plusSeconds(tokenExpirationMs / 1000))
                    .createdAt(LocalDateTime.now())
                    .build();
            passwordResetTokenRepository.save(resetToken);

            log.info("Password reset token created for user {}. Raw token (would be emailed): {}",
                    user.getEmail(), rawToken);
        });
    }

    public void validateResetToken(String token, String csrfToken) {
        String tokenHash = hashToken(token);
        PasswordResetToken resetToken = passwordResetTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new BusinessException(ErrorCode.TOKEN_INVALID));

        if (resetToken.getUsed()) {
            throw new BusinessException(ErrorCode.TOKEN_ALREADY_USED);
        }
        if (resetToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BusinessException(ErrorCode.TOKEN_EXPIRED_RESET);
        }
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        String tokenHash = hashToken(request.getToken());
        PasswordResetToken resetToken = passwordResetTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new BusinessException(ErrorCode.TOKEN_INVALID));

        if (resetToken.getUsed()) {
            throw new BusinessException(ErrorCode.TOKEN_ALREADY_USED);
        }
        if (resetToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BusinessException(ErrorCode.TOKEN_EXPIRED_RESET);
        }

        validatePasswordStrength(request.getNewPassword());

        SysUser user = sysUserRepository.findById(resetToken.getUserId())
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setUpdatedAt(LocalDateTime.now());
        sysUserRepository.save(user);

        resetToken.setUsed(true);
        passwordResetTokenRepository.save(resetToken);

        log.info("Password reset completed for user {}", user.getEmail());
    }

    public SysUser getCurrentUser() {
        Long userId = securityUtils.getCurrentUserId();
        if (userId == null) {
            throw new BusinessException(ErrorCode.TOKEN_EXPIRED);
        }
        return sysUserRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
    }

    private void validatePasswordStrength(String password) {
        if (password.length() < 8) {
            throw new BusinessException(ErrorCode.PASSWORD_TOO_WEAK, "密码长度至少8位");
        }
        if (!password.matches(".*[A-Z].*")) {
            throw new BusinessException(ErrorCode.PASSWORD_TOO_WEAK, "密码需包含大写字母");
        }
        if (!password.matches(".*[a-z].*")) {
            throw new BusinessException(ErrorCode.PASSWORD_TOO_WEAK, "密码需包含小写字母");
        }
        if (!password.matches(".*\\d.*")) {
            throw new BusinessException(ErrorCode.PASSWORD_TOO_WEAK, "密码需包含数字");
        }
        if (!password.matches(".*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>\\/?].*")) {
            throw new BusinessException(ErrorCode.PASSWORD_TOO_WEAK, "密码需包含特殊字符");
        }
    }

    private String generateRandomToken() {
        SecureRandom random = new SecureRandom();
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            String input = token + resetSecretKey;
            byte[] hash = digest.digest(input.getBytes());
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                hexString.append(String.format("%02x", b));
            }
            return hexString.toString();
        } catch (Exception e) {
            throw new RuntimeException("Failed to hash token", e);
        }
    }
}
