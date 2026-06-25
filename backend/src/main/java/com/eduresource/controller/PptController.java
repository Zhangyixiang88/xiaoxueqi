package com.eduresource.controller;

import com.eduresource.model.dto.ApiResponse;
import com.eduresource.model.dto.PageResponse;
import com.eduresource.model.dto.PptGenerateRequest;
import com.eduresource.model.vo.PptDesignVO;
import com.eduresource.security.SecurityUtils;
import com.eduresource.service.PptGenerationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/ppt")
@RequiredArgsConstructor
public class PptController {

    private final PptGenerationService pptGenerationService;
    private final SecurityUtils securityUtils;

    @PostMapping("/generate")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<PptDesignVO> generatePpt(@Valid @RequestBody PptGenerateRequest body) {
        Long userId = securityUtils.getCurrentUserId();
        PptDesignVO vo = pptGenerationService.generatePpt(body, userId);
        return ApiResponse.success(vo);
    }

    @GetMapping("/list")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<PageResponse<PptDesignVO>> listPptDesigns(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Long userId = securityUtils.getCurrentUserId();
        PageResponse<PptDesignVO> result = pptGenerationService.getPptDesigns(userId, page, size);
        return ApiResponse.success(result);
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<PptDesignVO> getPptDesign(@PathVariable Long id) {
        PptDesignVO vo = pptGenerationService.getPptDesign(id);
        return ApiResponse.success(vo);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<Void> deletePptDesign(@PathVariable Long id) {
        pptGenerationService.deletePptDesign(id);
        return ApiResponse.success(null);
    }

    @GetMapping("/{id}/download")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<Map<String, String>> getPptDownloadUrl(@PathVariable Long id) {
        String downloadUrl = pptGenerationService.getPptDownloadUrl(id);
        Map<String, String> result = new HashMap<>();
        result.put("downloadUrl", downloadUrl);
        return ApiResponse.success(result);
    }
}
