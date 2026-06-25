package com.eduresource.service;

import com.eduresource.exception.BusinessException;
import com.eduresource.exception.ErrorCode;
import com.eduresource.model.dto.PageResponse;
import com.eduresource.model.entity.Resource;
import com.eduresource.model.entity.SysCategory;
import com.eduresource.model.entity.SysTag;
import com.eduresource.model.entity.Work;
import com.eduresource.model.enums.MajorCategory;
import com.eduresource.model.enums.NotificationType;
import com.eduresource.model.enums.ResourceStatus;
import com.eduresource.model.vo.AuditLogVO;
import com.eduresource.model.vo.CategoryVO;
import com.eduresource.model.vo.ResourceVO;
import com.eduresource.model.vo.TagVO;
import com.eduresource.model.vo.WorkVO;
import com.eduresource.repository.AuditLogRepository;
import com.eduresource.repository.CompetitionRepository;
import com.eduresource.repository.ResourceRepository;
import com.eduresource.repository.ResourceTagRepository;
import com.eduresource.repository.SysCategoryRepository;
import com.eduresource.repository.SysTagRepository;
import com.eduresource.repository.SysUserRepository;
import com.eduresource.repository.WorkFileRepository;
import com.eduresource.repository.WorkRepository;
import com.eduresource.repository.WorkTagRepository;
import com.eduresource.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminService {

    private final ResourceRepository resourceRepository;
    private final WorkRepository workRepository;
    private final AuditLogRepository auditLogRepository;
    private final ResourceTagRepository resourceTagRepository;
    private final WorkTagRepository workTagRepository;
    private final SysUserRepository sysUserRepository;
    private final SysCategoryRepository sysCategoryRepository;
    private final SysTagRepository sysTagRepository;
    private final CompetitionRepository competitionRepository;
    private final WorkFileRepository workFileRepository;
    private final SecurityUtils securityUtils;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;
    private final FileProcessService fileProcessService;

    public Map<String, Object> getDashboard() {
        Map<String, Object> dashboard = new HashMap<>();

        dashboard.put("totalResources", resourceRepository.count());
        dashboard.put("totalWorks", workRepository.count());
        dashboard.put("totalUsers", sysUserRepository.count());
        dashboard.put("totalCompetitions", competitionRepository.count());

        // resourcesByStatus
        List<Resource> allResources = resourceRepository.findAll();
        Map<String, Long> resourcesByStatus = allResources.stream()
                .collect(Collectors.groupingBy(
                        r -> r.getStatus().name(),
                        Collectors.counting()));
        dashboard.put("resourcesByStatus", resourcesByStatus);

        // recentActivity - last 10 audit logs
        PageResponse<AuditLogVO> recentLogs = auditLogService.getAuditLogs(0, 10);
        dashboard.put("recentActivity", recentLogs.getContent());

        return dashboard;
    }

    public PageResponse<ResourceVO> getResourceReviewQueue(int page, int size) {
        Page<Resource> resourcePage = resourceRepository.findPendingReviewQueue(
                PageRequest.of(page, size));

        List<ResourceVO> vos = resourcePage.getContent().stream()
                .map(this::mapResourceToVO)
                .collect(Collectors.toList());

        return PageResponse.<ResourceVO>builder()
                .content(vos)
                .totalElements(resourcePage.getTotalElements())
                .totalPages(resourcePage.getTotalPages())
                .number(page)
                .size(size)
                .build();
    }

    public PageResponse<WorkVO> getWorkReviewQueue(int page, int size) {
        Page<Work> workPage = workRepository.findPendingReviewQueue(
                PageRequest.of(page, size));

        List<WorkVO> vos = workPage.getContent().stream()
                .map(this::mapWorkToVO)
                .collect(Collectors.toList());

        return PageResponse.<WorkVO>builder()
                .content(vos)
                .totalElements(workPage.getTotalElements())
                .totalPages(workPage.getTotalPages())
                .number(page)
                .size(size)
                .build();
    }

    @SuppressWarnings("unchecked")
    public <T> PageResponse<T> getReviewQueue(String type, int page, int size) {
        if ("resource".equalsIgnoreCase(type)) {
            return (PageResponse<T>) getResourceReviewQueue(page, size);
        } else if ("work".equalsIgnoreCase(type)) {
            return (PageResponse<T>) getWorkReviewQueue(page, size);
        } else {
            throw new BusinessException(ErrorCode.STATUS_ILLEGAL,
                    "不支持的类型：" + type + "，仅支持 resource 或 work");
        }
    }

    public Object getReviewDetail(String type, Long id) {
        if ("resource".equalsIgnoreCase(type)) {
            Resource resource = resourceRepository.findById(id)
                    .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));
            return mapResourceToVO(resource);
        } else if ("work".equalsIgnoreCase(type)) {
            Work work = workRepository.findById(id)
                    .orElseThrow(() -> new BusinessException(ErrorCode.WORK_NOT_FOUND));
            return mapWorkToVO(work);
        } else {
            throw new BusinessException(ErrorCode.STATUS_ILLEGAL,
                    "不支持的类型：" + type + "，仅支持 resource 或 work");
        }
    }

    @Transactional
    public ResourceVO claimResourceReviewItem(Long id, Long adminId) {
        Resource resource = resourceRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        if (resource.getStatus() != ResourceStatus.PENDING_REVIEW) {
            if (resource.getStatus() == ResourceStatus.UNDER_REVIEW) {
                if (!adminId.equals(resource.getReviewerId())) {
                    throw new BusinessException(ErrorCode.REVIEW_LOCK_CONFLICT,
                            "该资源已被其他管理员认领");
                }
                return mapResourceToVO(resource);
            }
            throw new BusinessException(ErrorCode.REVIEW_LOCK_CONFLICT,
                    "资源状态不是待审核状态，当前状态：" + resource.getStatus());
        }

        resource.setStatus(ResourceStatus.UNDER_REVIEW);
        resource.setReviewerId(adminId);
        resource.setUpdatedAt(LocalDateTime.now());
        resourceRepository.save(resource);

        log.info("Resource {} claimed by admin {}", id, adminId);
        return mapResourceToVO(resource);
    }

    @Transactional
    public WorkVO claimWorkReviewItem(Long id, Long adminId) {
        Work work = workRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.WORK_NOT_FOUND));

        if (work.getStatus() != ResourceStatus.PENDING_REVIEW) {
            if (work.getStatus() == ResourceStatus.UNDER_REVIEW) {
                if (!adminId.equals(work.getReviewerId())) {
                    throw new BusinessException(ErrorCode.REVIEW_LOCK_CONFLICT,
                            "该作品已被其他管理员认领");
                }
                return mapWorkToVO(work);
            }
            throw new BusinessException(ErrorCode.REVIEW_LOCK_CONFLICT,
                    "作品状态不是待审核状态，当前状态：" + work.getStatus());
        }

        work.setStatus(ResourceStatus.UNDER_REVIEW);
        work.setReviewerId(adminId);
        work.setUpdatedAt(LocalDateTime.now());
        workRepository.save(work);

        log.info("Work {} claimed by admin {}", id, adminId);
        return mapWorkToVO(work);
    }

    @Transactional
    public Object claimReviewItem(String type, Long id, Long adminId) {
        if ("resource".equalsIgnoreCase(type)) {
            return claimResourceReviewItem(id, adminId);
        } else if ("work".equalsIgnoreCase(type)) {
            return claimWorkReviewItem(id, adminId);
        } else {
            throw new BusinessException(ErrorCode.STATUS_ILLEGAL,
                    "不支持的类型：" + type + "，仅支持 resource 或 work");
        }
    }

    @Transactional
    public ResourceVO approveResourceReviewItem(Long id, Long adminId) {
        Resource resource = resourceRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        if (resource.getStatus() != ResourceStatus.UNDER_REVIEW) {
            throw new BusinessException(ErrorCode.STATUS_ILLEGAL,
                    "只有审核中的资源才能审批通过，当前状态：" + resource.getStatus());
        }

        if (!adminId.equals(resource.getReviewerId())) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED,
                    "只有认领该资源的审核员才能审批");
        }

        resource.setStatus(ResourceStatus.APPROVED);
        resource.setReviewedAt(LocalDateTime.now());
        resource.setUpdatedAt(LocalDateTime.now());
        resourceRepository.save(resource);

        // 通知上传者：审核通过
        notificationService.createNotification(
                resource.getUploaderId(),
                NotificationType.APPROVED,
                "资源审核通过",
                "您的资源「" + resource.getTitle() + "」已通过审核，可进行发布。",
                "RESOURCE",
                resource.getId());

        log.info("Resource {} approved by admin {}", id, adminId);
        return mapResourceToVO(resource);
    }

    @Transactional
    public WorkVO approveWorkReviewItem(Long id, Long adminId) {
        Work work = workRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.WORK_NOT_FOUND));

        if (work.getStatus() != ResourceStatus.UNDER_REVIEW) {
            throw new BusinessException(ErrorCode.STATUS_ILLEGAL,
                    "只有审核中的作品才能审批通过，当前状态：" + work.getStatus());
        }

        if (!adminId.equals(work.getReviewerId())) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED,
                    "只有认领该作品的审核员才能审批");
        }

        work.setStatus(ResourceStatus.APPROVED);
        work.setReviewedAt(LocalDateTime.now());
        work.setUpdatedAt(LocalDateTime.now());
        workRepository.save(work);

        // 通知上传者：审核通过
        notificationService.createNotification(
                work.getUploaderId(),
                NotificationType.APPROVED,
                "作品审核通过",
                "您的作品「" + work.getTitle() + "」已通过审核，可进行发布。",
                "WORK",
                work.getId());

        log.info("Work {} approved by admin {}", id, adminId);
        return mapWorkToVO(work);
    }

    @Transactional
    public Object approveReviewItem(String type, Long id, Long adminId) {
        if ("resource".equalsIgnoreCase(type)) {
            return approveResourceReviewItem(id, adminId);
        } else if ("work".equalsIgnoreCase(type)) {
            return approveWorkReviewItem(id, adminId);
        } else {
            throw new BusinessException(ErrorCode.STATUS_ILLEGAL,
                    "不支持的类型：" + type + "，仅支持 resource 或 work");
        }
    }

    @Transactional
    public ResourceVO rejectResourceReviewItem(Long id, String reason, Long adminId) {
        Resource resource = resourceRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        if (resource.getStatus() != ResourceStatus.UNDER_REVIEW) {
            throw new BusinessException(ErrorCode.STATUS_ILLEGAL,
                    "只有审核中的资源才能驳回，当前状态：" + resource.getStatus());
        }

        if (!adminId.equals(resource.getReviewerId())) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED,
                    "只有认领该资源的审核员才能驳回");
        }

        resource.setStatus(ResourceStatus.REJECTED);
        resource.setRejectReason(reason);
        resource.setReviewedAt(LocalDateTime.now());
        resource.setUpdatedAt(LocalDateTime.now());
        resourceRepository.save(resource);

        // 通知上传者：审核驳回
        String rejectMsg = reason != null && !reason.isBlank()
                ? "您的资源「" + resource.getTitle() + "」已被驳回，原因：" + reason
                : "您的资源「" + resource.getTitle() + "」已被驳回。";
        notificationService.createNotification(
                resource.getUploaderId(),
                NotificationType.REJECTED,
                "资源审核驳回",
                rejectMsg,
                "RESOURCE",
                resource.getId());

        log.info("Resource {} rejected by admin {}: {}", id, adminId, reason);
        return mapResourceToVO(resource);
    }

    @Transactional
    public WorkVO rejectWorkReviewItem(Long id, String reason, Long adminId) {
        Work work = workRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.WORK_NOT_FOUND));

        if (work.getStatus() != ResourceStatus.UNDER_REVIEW) {
            throw new BusinessException(ErrorCode.STATUS_ILLEGAL,
                    "只有审核中的作品才能驳回，当前状态：" + work.getStatus());
        }

        if (!adminId.equals(work.getReviewerId())) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED,
                    "只有认领该作品的审核员才能驳回");
        }

        work.setStatus(ResourceStatus.REJECTED);
        work.setRejectReason(reason);
        work.setReviewedAt(LocalDateTime.now());
        work.setUpdatedAt(LocalDateTime.now());
        workRepository.save(work);

        // 通知上传者：审核驳回
        String rejectMsg = reason != null && !reason.isBlank()
                ? "您的作品「" + work.getTitle() + "」已被驳回，原因：" + reason
                : "您的作品「" + work.getTitle() + "」已被驳回。";
        notificationService.createNotification(
                work.getUploaderId(),
                NotificationType.REJECTED,
                "作品审核驳回",
                rejectMsg,
                "WORK",
                work.getId());

        log.info("Work {} rejected by admin {}: {}", id, adminId, reason);
        return mapWorkToVO(work);
    }

    @Transactional
    public Object rejectReviewItem(String type, Long id, String reason, Long adminId) {
        if ("resource".equalsIgnoreCase(type)) {
            return rejectResourceReviewItem(id, reason, adminId);
        } else if ("work".equalsIgnoreCase(type)) {
            return rejectWorkReviewItem(id, reason, adminId);
        } else {
            throw new BusinessException(ErrorCode.STATUS_ILLEGAL,
                    "不支持的类型：" + type + "，仅支持 resource 或 work");
        }
    }

    @Transactional
    public ResourceVO publishResourceItem(Long id) {
        Resource resource = resourceRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        if (resource.getStatus() != ResourceStatus.APPROVED) {
            throw new BusinessException(ErrorCode.STATUS_ILLEGAL,
                    "只有已审批的资源才能发布，当前状态：" + resource.getStatus());
        }

        resource.setStatus(ResourceStatus.PUBLISHED);
        resource.setPublishedAt(LocalDateTime.now());
        resource.setUpdatedAt(LocalDateTime.now());
        resourceRepository.save(resource);

        // 通知上传者：已发布
        notificationService.createNotification(
                resource.getUploaderId(),
                NotificationType.PUBLISHED,
                "资源已发布",
                "您的资源「" + resource.getTitle() + "」已发布，现在所有用户都可以查看。",
                "RESOURCE",
                resource.getId());

        log.info("Resource {} published by admin", id);
        return mapResourceToVO(resource);
    }

    @Transactional
    public WorkVO publishWorkItem(Long id) {
        Work work = workRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.WORK_NOT_FOUND));

        if (work.getStatus() != ResourceStatus.APPROVED) {
            throw new BusinessException(ErrorCode.STATUS_ILLEGAL,
                    "只有已审批的作品才能发布，当前状态：" + work.getStatus());
        }

        work.setStatus(ResourceStatus.PUBLISHED);
        work.setPublishedAt(LocalDateTime.now());
        work.setUpdatedAt(LocalDateTime.now());
        workRepository.save(work);

        // 通知上传者：已发布
        notificationService.createNotification(
                work.getUploaderId(),
                NotificationType.PUBLISHED,
                "作品已发布",
                "您的作品「" + work.getTitle() + "」已发布，现在所有用户都可以查看。",
                "WORK",
                work.getId());

        log.info("Work {} published by admin", id);
        return mapWorkToVO(work);
    }

    @Transactional
    public Object publishItem(String type, Long id) {
        if ("resource".equalsIgnoreCase(type)) {
            return publishResourceItem(id);
        } else if ("work".equalsIgnoreCase(type)) {
            return publishWorkItem(id);
        } else {
            throw new BusinessException(ErrorCode.STATUS_ILLEGAL,
                    "不支持的类型：" + type + "，仅支持 resource 或 work");
        }
    }

    @Transactional
    public void deleteResourceItem(Long id) {
        Resource resource = resourceRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        resource.setStatus(ResourceStatus.DELETED);
        resource.setDeletedAt(LocalDateTime.now());
        resource.setUpdatedAt(LocalDateTime.now());
        resourceRepository.save(resource);

        log.info("Resource {} soft deleted by admin", id);
    }

    @Transactional
    public void deleteWorkItem(Long id) {
        Work work = workRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.WORK_NOT_FOUND));

        work.setStatus(ResourceStatus.DELETED);
        work.setDeletedAt(LocalDateTime.now());
        work.setUpdatedAt(LocalDateTime.now());
        workRepository.save(work);

        log.info("Work {} soft deleted by admin", id);
    }

    @Transactional
    public void adminDeleteItem(String type, Long id) {
        if ("resource".equalsIgnoreCase(type)) {
            deleteResourceItem(id);
        } else if ("work".equalsIgnoreCase(type)) {
            deleteWorkItem(id);
        } else {
            throw new BusinessException(ErrorCode.STATUS_ILLEGAL,
                    "不支持的类型：" + type + "，仅支持 resource 或 work");
        }
    }

    public PageResponse<AuditLogVO> getAuditLogs(int page, int size) {
        return auditLogService.getAuditLogs(page, size);
    }

    public List<CategoryVO> manageCategories(MajorCategory majorCategory) {
        List<SysCategory> categories;
        if (majorCategory != null) {
            categories = sysCategoryRepository.findByMajorCategory(majorCategory);
        } else {
            categories = sysCategoryRepository.findAll();
        }

        return categories.stream()
                .map(this::mapCategoryToVO)
                .collect(Collectors.toList());
    }

    @Transactional
    public CategoryVO createCategory(String name, Long parentId,
                                     MajorCategory majorCategory, Integer sortOrder) {
        SysCategory category = SysCategory.builder()
                .name(name)
                .parentId(parentId)
                .majorCategory(majorCategory != null ? majorCategory : MajorCategory.GENERAL)
                .sortOrder(sortOrder != null ? sortOrder : 0)
                .build();

        category = sysCategoryRepository.save(category);

        log.info("Category created: id={}, name={}, majorCategory={}",
                category.getId(), category.getName(), category.getMajorCategory());
        return mapCategoryToVO(category);
    }

    @Transactional
    public TagVO createTag(String name, MajorCategory majorCategory) {
        SysTag tag = SysTag.builder()
                .name(name)
                .majorCategory(majorCategory != null ? majorCategory : MajorCategory.GENERAL)
                .build();

        tag = sysTagRepository.save(tag);

        log.info("Tag created: id={}, name={}, majorCategory={}",
                tag.getId(), tag.getName(), tag.getMajorCategory());
        return TagVO.builder()
                .id(tag.getId())
                .name(tag.getName())
                .majorCategory(tag.getMajorCategory().name())
                .build();
    }

    private ResourceVO mapResourceToVO(Resource resource) {
        List<TagVO> tags = resourceTagRepository.findByResourceId(resource.getId()).stream()
                .map(rt -> sysTagRepository.findById(rt.getTagId())
                        .map(tag -> TagVO.builder()
                                .id(tag.getId())
                                .name(tag.getName())
                                .majorCategory(tag.getMajorCategory().name())
                                .build())
                        .orElse(null))
                .filter(t -> t != null)
                .collect(Collectors.toList());

        String fileUrl = fileProcessService.getFileUrl(resource.getFilePath());

        return ResourceVO.builder()
                .id(resource.getId())
                .title(resource.getTitle())
                .description(resource.getDescription())
                .filePath(resource.getFilePath())
                .fileSize(resource.getFileSize())
                .fileType(resource.getFileType())
                .fileUrl(fileUrl)
                .previewUrl(fileUrl)
                .coverUrl(resource.getCoverUrl())
                .categoryId(resource.getCategoryId())
                .uploaderId(resource.getUploaderId())
                .status(resource.getStatus().name())
                .rejectReason(resource.getRejectReason())
                .reviewerId(resource.getReviewerId())
                .version(resource.getVersion())
                .viewCount(resource.getViewCount())
                .likeCount(resource.getLikeCount())
                .commentCount(resource.getCommentCount())
                .downloadCount(resource.getDownloadCount())
                .tags(tags)
                .submittedAt(resource.getSubmittedAt())
                .reviewedAt(resource.getReviewedAt())
                .publishedAt(resource.getPublishedAt())
                .createdAt(resource.getCreatedAt())
                .updatedAt(resource.getUpdatedAt())
                .build();
    }

    private WorkVO mapWorkToVO(Work work) {
        List<TagVO> tags = workTagRepository.findByWorkId(work.getId()).stream()
                .map(wt -> sysTagRepository.findById(wt.getTagId())
                        .map(tag -> TagVO.builder()
                                .id(tag.getId())
                                .name(tag.getName())
                                .majorCategory(tag.getMajorCategory().name())
                                .build())
                        .orElse(null))
                .filter(t -> t != null)
                .collect(Collectors.toList());

        // 获取第一个文件作为预览
        String previewUrl = null;
        String previewFileType = null;
        var workFiles = workFileRepository.findByWorkIdOrderBySortOrderAsc(work.getId());
        if (!workFiles.isEmpty()) {
            var firstFile = workFiles.get(0);
            previewUrl = fileProcessService.getFileUrl(firstFile.getFilePath());
            previewFileType = firstFile.getFileType();
        }

        return WorkVO.builder()
                .id(work.getId())
                .title(work.getTitle())
                .description(work.getDescription())
                .coverUrl(work.getCoverUrl())
                .categoryId(work.getCategoryId())
                .uploaderId(work.getUploaderId())
                .workType(work.getWorkType() != null ? work.getWorkType().name() : null)
                .status(work.getStatus().name())
                .rejectReason(work.getRejectReason())
                .version(work.getVersion())
                .previewUrl(previewUrl)
                .fileType(previewFileType)
                .viewCount(work.getViewCount())
                .likeCount(work.getLikeCount())
                .commentCount(work.getCommentCount())
                .files(List.of())
                .tags(tags)
                .submittedAt(work.getSubmittedAt())
                .reviewedAt(work.getReviewedAt())
                .publishedAt(work.getPublishedAt())
                .createdAt(work.getCreatedAt())
                .updatedAt(work.getUpdatedAt())
                .build();
    }

    private CategoryVO mapCategoryToVO(SysCategory category) {
        List<CategoryVO> children = null;
        if (category.getParentId() == null) {
            children = sysCategoryRepository.findByParentId(category.getId()).stream()
                    .map(this::mapCategoryToVO)
                    .collect(Collectors.toList());
        }

        return CategoryVO.builder()
                .id(category.getId())
                .name(category.getName())
                .parentId(category.getParentId())
                .sortOrder(category.getSortOrder())
                .majorCategory(category.getMajorCategory() != null
                        ? category.getMajorCategory().name() : null)
                .children(children)
                .build();
    }
}
