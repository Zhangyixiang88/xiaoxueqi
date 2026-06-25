package com.eduresource.controller;

import com.eduresource.model.dto.ApiResponse;
import com.eduresource.model.dto.PageResponse;
import com.eduresource.model.dto.RejectRequest;
import com.eduresource.model.entity.SysUser;
import com.eduresource.model.enums.MajorCategory;
import com.eduresource.model.vo.AuditLogVO;
import com.eduresource.model.vo.CategoryVO;
import com.eduresource.model.vo.TagVO;
import com.eduresource.model.vo.UserVO;
import com.eduresource.repository.SysUserRepository;
import com.eduresource.security.SecurityUtils;
import com.eduresource.service.AdminService;
import com.eduresource.service.AuditLogService;
import com.eduresource.service.CompetitionScoreService;
import com.eduresource.service.CompetitionService;
import com.eduresource.service.CompetitionSubmissionService;
import com.eduresource.service.ResourceService;
import com.eduresource.service.UserService;
import com.eduresource.service.WorkService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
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

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;
    private final ResourceService resourceService;
    private final WorkService workService;
    private final AuditLogService auditLogService;
    private final CompetitionService competitionService;
    private final CompetitionSubmissionService competitionSubmissionService;
    private final CompetitionScoreService competitionScoreService;
    private final UserService userService;
    private final SysUserRepository sysUserRepository;
    private final SecurityUtils securityUtils;

    @GetMapping("/dashboard")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Map<String, Object>> getDashboard() {
        Map<String, Object> dashboard = adminService.getDashboard();
        return ApiResponse.success(dashboard);
    }

    @GetMapping("/review-queue")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<PageResponse> getReviewQueue(
            @RequestParam(defaultValue = "resource") String type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PageResponse response = adminService.getReviewQueue(type, page, size);
        return ApiResponse.success(response);
    }

    @GetMapping("/review/{type}/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Object> getReviewDetail(
            @PathVariable String type,
            @PathVariable Long id) {
        Object detail = adminService.getReviewDetail(type, id);
        return ApiResponse.success(detail);
    }

    @PostMapping("/claim/{type}/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> claimReviewItem(
            @PathVariable String type,
            @PathVariable Long id) {
        Long adminId = securityUtils.getCurrentUserId();
        adminService.claimReviewItem(type, id, adminId);
        return ApiResponse.success(null);
    }

    @PostMapping("/approve/{type}/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> approveReviewItem(
            @PathVariable String type,
            @PathVariable Long id) {
        Long adminId = securityUtils.getCurrentUserId();
        adminService.approveReviewItem(type, id, adminId);
        return ApiResponse.success(null);
    }

    @PostMapping("/reject/{type}/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> rejectReviewItem(
            @PathVariable String type,
            @PathVariable Long id,
            @Valid @RequestBody RejectRequest body) {
        Long adminId = securityUtils.getCurrentUserId();
        adminService.rejectReviewItem(type, id, body.getReason(), adminId);
        return ApiResponse.success(null);
    }

    @PostMapping("/publish/{type}/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> publishItem(
            @PathVariable String type,
            @PathVariable Long id) {
        adminService.publishItem(type, id);
        return ApiResponse.success(null);
    }

    @DeleteMapping("/delete/{type}/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> adminDeleteItem(
            @PathVariable String type,
            @PathVariable Long id) {
        adminService.adminDeleteItem(type, id);
        return ApiResponse.success(null);
    }

    @GetMapping("/audit-logs")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<PageResponse<AuditLogVO>> getAuditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PageResponse<AuditLogVO> logs = adminService.getAuditLogs(page, size);
        return ApiResponse.success(logs);
    }

    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<PageResponse<UserVO>> getUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<SysUser> userPage = sysUserRepository.findAll(PageRequest.of(page, size));

        List<UserVO> vos = userPage.getContent().stream()
                .map(user -> UserVO.builder()
                        .id(user.getId())
                        .username(user.getUsername())
                        .nickname(user.getNickname())
                        .email(user.getEmail())
                        .role(user.getRole().name())
                        .avatar(user.getAvatar())
                        .enabled(user.getEnabled())
                        .createdAt(user.getCreatedAt())
                        .build())
                .collect(Collectors.toList());

        PageResponse<UserVO> response = PageResponse.<UserVO>builder()
                .content(vos)
                .totalElements(userPage.getTotalElements())
                .totalPages(userPage.getTotalPages())
                .number(page)
                .size(size)
                .build();

        return ApiResponse.success(response);
    }

    @PutMapping("/users/{id}/role")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<UserVO> updateUserRole(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        String role = body.get("role");
        UserVO vo = userService.updateUserRole(id, role);
        return ApiResponse.success(vo);
    }

    @PostMapping("/categories")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<CategoryVO> createCategory(@RequestBody Map<String, Object> body) {
        String name = (String) body.get("name");
        Long parentId = body.get("parentId") != null
                ? ((Number) body.get("parentId")).longValue() : null;
        String majorCategoryStr = (String) body.get("majorCategory");
        MajorCategory majorCategory = majorCategoryStr != null
                ? MajorCategory.valueOf(majorCategoryStr.toUpperCase()) : null;
        Integer sortOrder = body.get("sortOrder") != null
                ? ((Number) body.get("sortOrder")).intValue() : null;

        CategoryVO vo = adminService.createCategory(name, parentId, majorCategory, sortOrder);
        return ApiResponse.success(vo);
    }

    @PostMapping("/tags")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<TagVO> createTag(@RequestBody Map<String, Object> body) {
        String name = (String) body.get("name");
        String majorCategoryStr = (String) body.get("majorCategory");
        MajorCategory majorCategory = majorCategoryStr != null
                ? MajorCategory.valueOf(majorCategoryStr.toUpperCase()) : null;

        TagVO vo = adminService.createTag(name, majorCategory);
        return ApiResponse.success(vo);
    }

    @GetMapping("/categories")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<CategoryVO>> getCategories() {
        List<CategoryVO> categories = adminService.manageCategories(null);
        return ApiResponse.success(categories);
    }
}
