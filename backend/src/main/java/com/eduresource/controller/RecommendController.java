package com.eduresource.controller;

import com.eduresource.model.dto.ApiResponse;
import com.eduresource.model.vo.ResourceVO;
import com.eduresource.model.vo.WorkVO;
import com.eduresource.security.SecurityUtils;
import com.eduresource.service.RecommendService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/recommend")
@RequiredArgsConstructor
public class RecommendController {

    private final RecommendService recommendService;
    private final SecurityUtils securityUtils;

    @GetMapping("/resources")
    public ApiResponse<List<ResourceVO>> getRecommendations(
            @RequestParam(defaultValue = "10") int limit) {
        List<ResourceVO> vos = recommendService.getRecommendations(limit);
        return ApiResponse.success(vos);
    }

    @GetMapping("/works")
    public ApiResponse<List<WorkVO>> getRecommendedWorks(
            @RequestParam(defaultValue = "10") int limit) {
        List<WorkVO> vos = recommendService.getRecommendedWorks(limit);
        return ApiResponse.success(vos);
    }

    @GetMapping("/similar/{resourceId}")
    public ApiResponse<List<ResourceVO>> getSimilarResources(
            @PathVariable Long resourceId,
            @RequestParam(defaultValue = "5") int limit) {
        List<ResourceVO> vos = recommendService.getSimilarResources(resourceId, limit);
        return ApiResponse.success(vos);
    }
}
