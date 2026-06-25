package com.eduresource.controller;

import com.eduresource.model.dto.ApiResponse;
import com.eduresource.model.dto.UpdateAvatarRequest;
import com.eduresource.model.dto.UpdateNicknameRequest;
import com.eduresource.model.vo.UserVO;
import com.eduresource.security.SecurityUtils;
import com.eduresource.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final SecurityUtils securityUtils;

    @PutMapping("/profile/nickname")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<UserVO> updateNickname(@Valid @RequestBody UpdateNicknameRequest request) {
        Long userId = securityUtils.getCurrentUserId();
        UserVO vo = userService.updateNickname(userId, request.getNickname());
        return ApiResponse.success(vo);
    }

    @PutMapping("/profile/avatar")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<UserVO> updateAvatar(@Valid @RequestBody UpdateAvatarRequest request) {
        Long userId = securityUtils.getCurrentUserId();
        UserVO vo = userService.updateAvatar(userId, request.getAvatar());
        return ApiResponse.success(vo);
    }

    @GetMapping("/profile")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<Map<String, Object>> getProfile() {
        Long userId = securityUtils.getCurrentUserId();
        Map<String, Object> profile = userService.getUserProfile(userId);
        return ApiResponse.success(profile);
    }
}
