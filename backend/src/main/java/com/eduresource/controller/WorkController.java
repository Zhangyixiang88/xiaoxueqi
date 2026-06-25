package com.eduresource.controller;

import com.eduresource.model.dto.ApiResponse;
import com.eduresource.model.dto.PageResponse;
import com.eduresource.model.dto.WorkCreateRequest;
import com.eduresource.model.dto.WorkUpdateRequest;
import com.eduresource.model.enums.ResourceStatus;
import com.eduresource.model.enums.WorkType;
import com.eduresource.model.vo.WorkDetailVO;
import com.eduresource.model.vo.WorkVO;
import com.eduresource.security.SecurityUtils;
import com.eduresource.service.WorkService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/works")
@RequiredArgsConstructor
public class WorkController {

    private final WorkService workService;
    private final SecurityUtils securityUtils;

    @PostMapping("/create")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<WorkVO> createWork(
            @RequestParam("title") String title,
            @RequestParam(value = "description", required = false, defaultValue = "") String description,
            @RequestParam(value = "categoryId", required = false) Long categoryId,
            @RequestParam("workType") String workType,
            @RequestParam(value = "status", defaultValue = "DRAFT") String status,
            @RequestParam(value = "tagIds", required = false) List<Long> tagIds,
            @RequestParam(value = "files", required = false) List<MultipartFile> files) {
        Long uploaderId = securityUtils.getCurrentUserId();
        WorkCreateRequest request = WorkCreateRequest.builder()
                .title(title)
                .description(description)
                .categoryId(categoryId)
                .workType(workType)
                .status(status)
                .tagIds(tagIds)
                .build();
        WorkVO vo = workService.createWork(request, files, uploaderId);
        return ApiResponse.success(vo);
    }

    @GetMapping
    public ApiResponse<PageResponse<WorkVO>> listWorks(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String workType,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        ResourceStatus resourceStatus = null;
        if (status != null && !status.isBlank()) {
            try {
                resourceStatus = ResourceStatus.valueOf(status.toUpperCase());
            } catch (IllegalArgumentException e) {
                resourceStatus = null;
            }
        }
        WorkType wt = null;
        if (workType != null && !workType.isBlank()) {
            try {
                wt = WorkType.valueOf(workType.toUpperCase());
            } catch (IllegalArgumentException e) {
                wt = null;
            }
        }
        PageResponse<WorkVO> result = workService.listWorks(resourceStatus, categoryId, wt, page, size);
        return ApiResponse.success(result);
    }

    @GetMapping("/{id}")
    public ApiResponse<WorkDetailVO> getWorkById(@PathVariable Long id) {
        WorkDetailVO vo = workService.getWorkById(id);
        return ApiResponse.success(vo);
    }

    @PutMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<WorkVO> updateWork(@PathVariable Long id,
                                           @RequestBody WorkUpdateRequest request) {
        WorkVO vo = workService.updateWork(id, request);
        return ApiResponse.success(vo);
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<Void> submitWork(@PathVariable Long id) {
        workService.submitWork(id);
        return ApiResponse.success("提交审核成功", null);
    }

    @PostMapping("/{id}/resubmit")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<Void> resubmitWork(@PathVariable Long id,
                                           @RequestBody WorkUpdateRequest request) {
        workService.resubmitWork(id, request);
        return ApiResponse.success(null);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<Void> deleteWork(@PathVariable Long id) {
        workService.deleteWork(id);
        return ApiResponse.success(null);
    }

    @GetMapping("/top")
    public ApiResponse<List<WorkVO>> getTopWorks(@RequestParam(defaultValue = "10") int limit) {
        List<WorkVO> vos = workService.getTopWorks(limit);
        return ApiResponse.success(vos);
    }

    @GetMapping("/my")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<PageResponse<WorkVO>> getMyWorks(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Long userId = securityUtils.getCurrentUserId();
        PageResponse<WorkVO> result = workService.getUserWorks(userId, page, size);
        return ApiResponse.success(result);
    }
}
