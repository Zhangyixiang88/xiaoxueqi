package com.eduresource.controller;

import com.eduresource.model.dto.ApiResponse;
import com.eduresource.model.dto.ViewRecordRequest;
import com.eduresource.model.vo.ViewRecordVO;
import com.eduresource.security.SecurityUtils;
import com.eduresource.service.ViewService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/views")
@RequiredArgsConstructor
public class ViewController {

    private final ViewService viewService;
    private final SecurityUtils securityUtils;

    @PostMapping("/record")
    public ApiResponse<ViewRecordVO> recordView(@Valid @RequestBody ViewRecordRequest request,
                                                 HttpServletRequest httpServletRequest) {
        ViewRecordVO vo = viewService.recordView(request, httpServletRequest);
        return ApiResponse.success(vo);
    }

    @GetMapping("/count")
    public ApiResponse<ViewRecordVO> getViewCount(
            @RequestParam String targetType,
            @RequestParam Long targetId) {
        ViewRecordVO vo = viewService.getViewCount(targetType, targetId);
        return ApiResponse.success(vo);
    }

    @GetMapping("/top")
    public ApiResponse<List<Map<String, Object>>> getTopViewed(
            @RequestParam String targetType,
            @RequestParam(defaultValue = "10") int limit) {
        List<Map<String, Object>> result = viewService.getTopViewed(targetType, limit);
        return ApiResponse.success(result);
    }
}
