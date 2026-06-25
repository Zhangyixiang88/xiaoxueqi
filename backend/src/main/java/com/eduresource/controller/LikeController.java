package com.eduresource.controller;

import com.eduresource.model.dto.ApiResponse;
import com.eduresource.model.dto.LikeToggleRequest;
import com.eduresource.model.vo.LikeCountVO;
import com.eduresource.model.vo.LikeStatusVO;
import com.eduresource.security.SecurityUtils;
import com.eduresource.service.LikeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api/likes")
@RequiredArgsConstructor
public class LikeController {

    private final LikeService likeService;
    private final SecurityUtils securityUtils;

    @PostMapping("/toggle")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<LikeStatusVO> toggleLike(@Valid @RequestBody LikeToggleRequest request) {
        LikeStatusVO vo = likeService.toggleLike(request);
        return ApiResponse.success(vo);
    }

    @GetMapping("/status")
    public ApiResponse<LikeStatusVO> getLikeStatus(
            @RequestParam String targetType,
            @RequestParam Long targetId) {
        LikeStatusVO vo = likeService.getLikeStatus(targetType, targetId);
        return ApiResponse.success(vo);
    }

    @GetMapping("/count")
    public ApiResponse<LikeCountVO> getLikeCount(
            @RequestParam String targetType,
            @RequestParam Long targetId) {
        LikeCountVO vo = likeService.getLikeCount(targetType, targetId);
        return ApiResponse.success(vo);
    }
}
