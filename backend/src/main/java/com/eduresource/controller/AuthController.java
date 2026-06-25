package com.eduresource.controller;

import com.eduresource.model.dto.ApiResponse;
import com.eduresource.model.dto.ForgotPasswordRequest;
import com.eduresource.model.dto.LoginRequest;
import com.eduresource.model.dto.RegisterRequest;
import com.eduresource.model.dto.ResetPasswordRequest;
import com.eduresource.model.dto.ValidateResetTokenRequest;
import com.eduresource.model.entity.SysUser;
import com.eduresource.model.vo.LoginVO;
import com.eduresource.model.vo.UserVO;
import com.eduresource.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public ApiResponse<LoginVO> login(@Valid @RequestBody LoginRequest request) {
        LoginVO vo = authService.login(request);
        return ApiResponse.success(vo);
    }

    @PostMapping("/register")
    public ApiResponse<LoginVO> register(@Valid @RequestBody RegisterRequest request) {
        LoginVO vo = authService.register(request);
        return ApiResponse.success(vo);
    }

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<UserVO> me() {
        SysUser user = authService.getCurrentUser();
        UserVO vo = UserVO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .nickname(user.getNickname())
                .email(user.getEmail())
                .role(user.getRole().name())
                .avatar(user.getAvatar())
                .enabled(user.getEnabled())
                .createdAt(user.getCreatedAt())
                .build();
        return ApiResponse.success(vo);
    }

    @PostMapping("/forgot-password")
    public ApiResponse<Void> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.forgotPassword(request);
        return ApiResponse.success("已发送重置邮件", null);
    }

    @PostMapping("/validate-reset-token")
    public ApiResponse<Void> validateResetToken(@Valid @RequestBody ValidateResetTokenRequest request) {
        authService.validateResetToken(request.getToken(), request.getCsrfToken());
        return ApiResponse.success("令牌有效", null);
    }

    @PostMapping("/reset-password")
    public ApiResponse<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return ApiResponse.success("密码重置成功", null);
    }
}
