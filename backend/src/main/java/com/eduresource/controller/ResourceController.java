package com.eduresource.controller;

import com.eduresource.model.dto.ApiResponse;
import com.eduresource.model.dto.PageResponse;
import com.eduresource.model.dto.ResourceUpdateRequest;
import com.eduresource.model.dto.ResourceUploadRequest;
import com.eduresource.model.enums.ResourceStatus;
import com.eduresource.model.vo.ResourceDetailVO;
import com.eduresource.model.vo.ResourceVO;
import com.eduresource.exception.BusinessException;
import com.eduresource.exception.ErrorCode;
import com.eduresource.security.SecurityUtils;
import com.eduresource.service.ResourceService;
import com.eduresource.service.ResourceStatusService;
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

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/resources")
@RequiredArgsConstructor
public class ResourceController {

    private final ResourceService resourceService;
    private final SecurityUtils securityUtils;
    private final ResourceStatusService resourceStatusService;

    @PostMapping("/upload")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<ResourceVO> uploadResource(
            @RequestParam("file") MultipartFile file,
            @RequestParam("title") String title,
            @RequestParam("description") String description,
            @RequestParam("categoryId") Long categoryId,
            @RequestParam(value = "tagIds", required = false) List<Long> tagIds,
            @RequestParam(value = "majorCategory", required = false) String majorCategory) {
        Long uploaderId = securityUtils.getCurrentUserId();
        log.info("Upload request: uploaderId={}, title={}, categoryId={}, fileSize={}", 
                uploaderId, title, categoryId, file.getSize());
        ResourceUploadRequest request = ResourceUploadRequest.builder()
                .title(title)
                .description(description)
                .categoryId(categoryId)
                .tagIds(tagIds)
                .majorCategory(majorCategory)
                .status("DRAFT")
                .build();
        try {
            ResourceVO vo = resourceService.uploadResource(request, file, uploaderId);
            return ApiResponse.success(vo);
        } catch (Exception e) {
            log.error("Upload failed: {}", e.getMessage(), e);
            throw e;
        }
    }

    @GetMapping
    public ApiResponse<PageResponse<ResourceVO>> listResources(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long tagId,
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
        PageResponse<ResourceVO> result = resourceService.listResources(resourceStatus, categoryId, tagId, page, size);
        return ApiResponse.success(result);
    }

    @GetMapping("/{id}")
    public ApiResponse<ResourceDetailVO> getResourceById(@PathVariable Long id) {
        ResourceDetailVO vo = resourceService.getResourceById(id);
        return ApiResponse.success(vo);
    }

    @PutMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<ResourceVO> updateResource(@PathVariable Long id,
                                                   @RequestBody ResourceUpdateRequest request) {
        ResourceVO vo = resourceService.updateResource(id, request);
        return ApiResponse.success(vo);
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<Void> submitResource(@PathVariable Long id) {
        resourceService.submitResource(id);
        return ApiResponse.success(null);
    }

    @PostMapping("/{id}/resubmit")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<Void> resubmitResource(@PathVariable Long id,
                                               @RequestBody ResourceUpdateRequest request) {
        resourceService.resubmitResource(id, request);
        return ApiResponse.success(null);
    }

    @PostMapping("/{id}/publish")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<ResourceVO> publishResource(@PathVariable Long id) {
        Long userId = securityUtils.getCurrentUserId();
        ResourceDetailVO detail = resourceService.getResourceById(id);
        if (!detail.getUploaderId().equals(userId)) {
            log.warn("User {} attempted to publish resource {} owned by {}",
                    userId, id, detail.getUploaderId());
            throw new BusinessException(ErrorCode.NOT_RESOURCE_OWNER,
                    "只能发布自己的资源");
        }
        ResourceVO vo = resourceStatusService.publishResource(id);
        return ApiResponse.success(vo);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<Void> deleteResource(@PathVariable Long id) {
        resourceService.deleteResource(id);
        return ApiResponse.success(null);
    }

    @GetMapping("/{id}/download")
    public ApiResponse<ResourceVO> downloadResource(@PathVariable Long id) {
        ResourceVO vo = resourceService.downloadResource(id);
        return ApiResponse.success(vo);
    }

    @GetMapping("/{id}/preview")
    public ApiResponse<Map<String, String>> previewResource(@PathVariable Long id) {
        String previewUrl = resourceService.getPreviewUrl(id);
        Map<String, String> result = new HashMap<>();
        result.put("previewUrl", previewUrl);
        return ApiResponse.success(result);
    }

    @GetMapping("/my")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<PageResponse<ResourceVO>> getMyResources(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PageResponse<ResourceVO> result = resourceService.getMyResources(page, size);
        return ApiResponse.success(result);
    }
}
