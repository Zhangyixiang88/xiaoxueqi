package com.eduresource.service;

import com.eduresource.exception.BusinessException;
import com.eduresource.exception.ErrorCode;
import com.eduresource.model.dto.PageResponse;
import com.eduresource.model.dto.ResourceUpdateRequest;
import com.eduresource.model.dto.ResourceUploadRequest;
import com.eduresource.model.entity.Resource;
import com.eduresource.model.entity.ResourceContent;
import com.eduresource.model.entity.ResourceTag;
import com.eduresource.model.entity.SysCategory;
import com.eduresource.model.entity.SysUser;
import com.eduresource.model.enums.CommentTargetType;
import com.eduresource.model.enums.NotificationType;
import com.eduresource.model.enums.ResourceStatus;
import com.eduresource.model.enums.UserRole;
import com.eduresource.model.vo.ResourceDetailVO;
import com.eduresource.model.vo.ResourceVO;
import com.eduresource.model.vo.TagVO;
import com.eduresource.repository.LikeRecordRepository;
import com.eduresource.repository.ResourceContentRepository;
import com.eduresource.repository.ResourceRepository;
import com.eduresource.repository.ResourceTagRepository;
import com.eduresource.repository.SysCategoryRepository;
import com.eduresource.repository.SysTagRepository;
import com.eduresource.repository.SysUserRepository;
import com.eduresource.security.SecurityUtils;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Subquery;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ResourceService {

    private final ResourceRepository resourceRepository;
    private final ResourceTagRepository resourceTagRepository;
    private final SysTagRepository sysTagRepository;
    private final SysCategoryRepository sysCategoryRepository;
    private final SysUserRepository sysUserRepository;
    private final LikeRecordRepository likeRecordRepository;
    private final ResourceContentRepository resourceContentRepository;
    private final SecurityUtils securityUtils;
    private final FileProcessService fileProcessService;
    private final NotificationService notificationService;
    private final AudioProcessService audioProcessService;

    @Value("${kkfileview.base-url:http://localhost:8012}")
    private String kkFileViewBaseUrl;

    @Transactional
    public ResourceVO uploadResource(ResourceUploadRequest request, MultipartFile file, Long uploaderId) {
        ResourceStatus initialStatus;
        try {
            initialStatus = ResourceStatus.valueOf(request.getStatus().toUpperCase());
        } catch (IllegalArgumentException e) {
            initialStatus = ResourceStatus.DRAFT;
        }

        Resource resource = Resource.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .categoryId(request.getCategoryId())
                .uploaderId(uploaderId)
                .status(initialStatus)
                .version(1)
                .build();

        if (file != null && !file.isEmpty()) {
            String module = "resources";
            Map<String, Object> fileInfo = fileProcessService.uploadFile(file, module);
            resource.setFilePath((String) fileInfo.get("path"));
            resource.setFileSize((Long) fileInfo.get("size"));
            resource.setFileType((String) fileInfo.get("type"));
        }

        resource = resourceRepository.save(resource);

        Long savedResourceId = resource.getId();
        if (request.getTagIds() != null && !request.getTagIds().isEmpty()) {
            List<ResourceTag> resourceTags = request.getTagIds().stream()
                    .map(tagId -> ResourceTag.builder()
                            .resourceId(savedResourceId)
                            .tagId(tagId)
                            .build())
                    .collect(Collectors.toList());
            resourceTagRepository.saveAll(resourceTags);
        }

        log.info("Resource uploaded: id={}, title={}, uploaderId={}", resource.getId(), resource.getTitle(), uploaderId);

        // 对视频文件触发异步AI处理（音频提取 + 转写 + 总结）
        if (resource.getFileType() != null) {
            String ft = resource.getFileType().toLowerCase();
            if (Set.of("mp4", "avi", "mov", "webm").contains(ft)) {
                try {
                    audioProcessService.processAudio(resource.getId());
                    log.info("AI processing triggered for video resource {}", resource.getId());
                } catch (Exception e) {
                    log.warn("Failed to trigger AI processing for resource {}: {}", resource.getId(), e.getMessage());
                }
            }
        }

        return mapToVO(resource);
    }

    public ResourceDetailVO getResourceById(Long id) {
        Resource resource = resourceRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        Long currentUserId = securityUtils.getCurrentUserId();
        boolean liked = false;
        if (currentUserId != null) {
            liked = likeRecordRepository.existsByUserIdAndTargetTypeAndTargetId(
                    currentUserId, CommentTargetType.RESOURCE, id);
        }

        return mapToDetailVO(resource, liked);
    }

    public PageResponse<ResourceVO> listResources(ResourceStatus status, Long categoryId, Long tagId, int page, int size) {
        String currentUserRole = securityUtils.getCurrentUserRole();
        boolean isAdmin = "ROLE_ADMIN".equals(currentUserRole);

        Specification<Resource> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            } else if (!isAdmin) {
                predicates.add(cb.equal(root.get("status"), ResourceStatus.PUBLISHED));
            }

            if (categoryId != null) {
                predicates.add(cb.equal(root.get("categoryId"), categoryId));
            }

            if (tagId != null) {
                Subquery<Long> subquery = query.subquery(Long.class);
                jakarta.persistence.criteria.Root<ResourceTag> rtRoot = subquery.from(ResourceTag.class);
                subquery.select(rtRoot.get("resourceId"))
                        .where(cb.equal(rtRoot.get("tagId"), tagId));
                predicates.add(cb.in(root.get("id")).value(subquery));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<Resource> resourcePage = resourceRepository.findAll(spec,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));

        List<ResourceVO> vos = resourcePage.getContent().stream()
                .map(this::mapToVO)
                .collect(Collectors.toList());

        return PageResponse.<ResourceVO>builder()
                .content(vos)
                .totalElements(resourcePage.getTotalElements())
                .totalPages(resourcePage.getTotalPages())
                .number(page)
                .size(size)
                .build();
    }

    @Transactional
    public ResourceVO submitResource(Long id) {
        Resource resource = resourceRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        if (resource.getStatus() != ResourceStatus.DRAFT) {
            throw new BusinessException(ErrorCode.STATUS_ILLEGAL,
                    "只有草稿状态的资源才能提交，当前状态：" + resource.getStatus());
        }

        resource.setStatus(ResourceStatus.PENDING_REVIEW);
        resource.setSubmittedAt(LocalDateTime.now());
        resource.setUpdatedAt(LocalDateTime.now());
        resourceRepository.save(resource);

        // 通知所有管理员：有新资源待审核
        notifyAdmins(
                NotificationType.SUBMITTED,
                "新资源待审核",
                "用户提交了资源「" + resource.getTitle() + "」，请尽快审核。",
                "RESOURCE",
                resource.getId());

        log.info("Resource {} submitted for review", id);
        return mapToVO(resource);
    }

    @Transactional
    public ResourceVO resubmitResource(Long id, ResourceUpdateRequest request) {
        Resource resource = resourceRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        if (resource.getStatus() != ResourceStatus.REJECTED) {
            throw new BusinessException(ErrorCode.STATUS_ILLEGAL,
                    "只有被驳回的资源才能重新提交，当前状态：" + resource.getStatus());
        }

        if (request.getTitle() != null) {
            resource.setTitle(request.getTitle());
        }
        if (request.getDescription() != null) {
            resource.setDescription(request.getDescription());
        }
        if (request.getCategoryId() != null) {
            resource.setCategoryId(request.getCategoryId());
        }

        resource.setStatus(ResourceStatus.PENDING_REVIEW);
        resource.setVersion(resource.getVersion() + 1);
        resource.setRejectReason(null);
        resource.setSubmittedAt(LocalDateTime.now());
        resource.setUpdatedAt(LocalDateTime.now());
        resourceRepository.save(resource);

        if (request.getTagIds() != null) {
            resourceTagRepository.deleteByResourceId(id);
            List<ResourceTag> resourceTags = request.getTagIds().stream()
                    .map(tagId -> ResourceTag.builder()
                            .resourceId(resource.getId())
                            .tagId(tagId)
                            .build())
                    .collect(Collectors.toList());
            resourceTagRepository.saveAll(resourceTags);
        }

        // 通知管理员：有资源重新提交审核
        notifyAdmins(
                NotificationType.SUBMITTED,
                "资源重新提交审核",
                "用户重新提交了资源「" + resource.getTitle() + "」（第 " + resource.getVersion() + " 版），请尽快审核。",
                "RESOURCE",
                resource.getId());

        log.info("Resource {} resubmitted for review, version {}", id, resource.getVersion());
        return mapToVO(resource);
    }

    @Transactional
    public void deleteResource(Long id) {
        Resource resource = resourceRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        Long currentUserId = securityUtils.getCurrentUserId();
        if (!resource.getUploaderId().equals(currentUserId)) {
            String role = securityUtils.getCurrentUserRole();
            if (!"ROLE_ADMIN".equals(role)) {
                throw new BusinessException(ErrorCode.ACCESS_DENIED);
            }
        }

        resource.setStatus(ResourceStatus.DELETED);
        resource.setDeletedAt(LocalDateTime.now());
        resource.setUpdatedAt(LocalDateTime.now());
        resourceRepository.save(resource);

        log.info("Resource {} soft deleted", id);
    }

    public PageResponse<ResourceVO> getUserResources(Long userId, int page, int size) {
        Page<Resource> resourcePage = resourceRepository.findByUploaderId(userId,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));

        List<ResourceVO> vos = resourcePage.getContent().stream()
                .map(this::mapToVO)
                .collect(Collectors.toList());

        return PageResponse.<ResourceVO>builder()
                .content(vos)
                .totalElements(resourcePage.getTotalElements())
                .totalPages(resourcePage.getTotalPages())
                .number(page)
                .size(size)
                .build();
    }

    public PageResponse<ResourceVO> getMyResources(int page, int size) {
        Long userId = securityUtils.getCurrentUserId();
        if (userId == null) {
            throw new BusinessException(ErrorCode.TOKEN_EXPIRED);
        }
        return getUserResources(userId, page, size);
    }

    @Transactional
    public ResourceVO updateResource(Long id, ResourceUpdateRequest request) {
        Resource resource = resourceRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        Long currentUserId = securityUtils.getCurrentUserId();
        if (!resource.getUploaderId().equals(currentUserId)) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }

        if (request.getTitle() != null) {
            resource.setTitle(request.getTitle());
        }
        if (request.getDescription() != null) {
            resource.setDescription(request.getDescription());
        }
        if (request.getCategoryId() != null) {
            resource.setCategoryId(request.getCategoryId());
        }

        resource.setUpdatedAt(LocalDateTime.now());
        resourceRepository.save(resource);

        if (request.getTagIds() != null) {
            resourceTagRepository.deleteByResourceId(id);
            List<ResourceTag> resourceTags = request.getTagIds().stream()
                    .map(tagId -> ResourceTag.builder()
                            .resourceId(resource.getId())
                            .tagId(tagId)
                            .build())
                    .collect(Collectors.toList());
            resourceTagRepository.saveAll(resourceTags);
        }

        log.info("Resource {} updated", id);
        return mapToVO(resource);
    }

    @Transactional
    public ResourceVO downloadResource(Long id) {
        Resource resource = resourceRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        if (resource.getStatus() != ResourceStatus.PUBLISHED) {
            throw new BusinessException(ErrorCode.STATUS_ILLEGAL,
                    "只能下载已发布的资源，当前状态：" + resource.getStatus());
        }

        resource.setDownloadCount(resource.getDownloadCount() + 1);
        resourceRepository.save(resource);

        log.info("Resource {} downloaded, count: {}", id, resource.getDownloadCount());
        return mapToVO(resource);
    }

    public String getPreviewUrl(Long id) {
        Resource resource = resourceRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        if (resource.getStatus() != ResourceStatus.PUBLISHED) {
            throw new BusinessException(ErrorCode.STATUS_ILLEGAL,
                    "只能预览已发布的资源");
        }

        String fileUrl = fileProcessService.getFileUrl(resource.getFilePath());
        if (fileUrl == null) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "文件路径无效");
        }

        return kkFileViewBaseUrl + "/onlinePreview?url=" + java.net.URLEncoder.encode(fileUrl, java.nio.charset.StandardCharsets.UTF_8);
    }

    private ResourceVO mapToVO(Resource resource) {
        String categoryName = null;
        if (resource.getCategoryId() != null) {
            categoryName = sysCategoryRepository.findById(resource.getCategoryId())
                    .map(SysCategory::getName)
                    .orElse(null);
        }

        String uploaderName = sysUserRepository.findById(resource.getUploaderId())
                .map(SysUser::getNickname)
                .orElse(null);

        String reviewerName = null;
        if (resource.getReviewerId() != null) {
            reviewerName = sysUserRepository.findById(resource.getReviewerId())
                    .map(SysUser::getNickname)
                    .orElse(null);
        }

        List<TagVO> tags = resourceTagRepository.findByResourceId(resource.getId()).stream()
                .map(rt -> sysTagRepository.findById(rt.getTagId())
                        .map(tag -> TagVO.builder()
                                .id(tag.getId())
                                .name(tag.getName())
                                .majorCategory(tag.getMajorCategory().name())
                                .build())
                        .orElse(null))
                .filter(tag -> tag != null)
                .collect(Collectors.toList());

        return ResourceVO.builder()
                .id(resource.getId())
                .title(resource.getTitle())
                .description(resource.getDescription())
                .filePath(resource.getFilePath())
                .fileSize(resource.getFileSize())
                .fileType(resource.getFileType())
                .coverUrl(resource.getCoverUrl())
                .categoryId(resource.getCategoryId())
                .categoryName(categoryName)
                .uploaderId(resource.getUploaderId())
                .uploaderName(uploaderName)
                .status(resource.getStatus().name())
                .rejectReason(resource.getRejectReason())
                .reviewerId(resource.getReviewerId())
                .reviewerName(reviewerName)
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

    private ResourceDetailVO mapToDetailVO(Resource resource, boolean liked) {
        ResourceVO baseVO = mapToVO(resource);

        String fileUrl = null;
        if (resource.getFilePath() != null) {
            fileUrl = fileProcessService.getFileUrl(resource.getFilePath());
        }

        String previewUrl = null;
        if (resource.getStatus() == ResourceStatus.PUBLISHED && resource.getFilePath() != null) {
            String encodedUrl = java.net.URLEncoder.encode(
                    fileProcessService.getFileUrl(resource.getFilePath()),
                    java.nio.charset.StandardCharsets.UTF_8);
            previewUrl = kkFileViewBaseUrl + "/onlinePreview?url=" + encodedUrl;
        }

        String textContent = resourceContentRepository.findByResourceId(resource.getId())
                .map(ResourceContent::getTextContent)
                .orElse(null);

        ResourceDetailVO detailVO = new ResourceDetailVO();
        detailVO.setId(baseVO.getId());
        detailVO.setTitle(baseVO.getTitle());
        detailVO.setDescription(baseVO.getDescription());
        detailVO.setFilePath(baseVO.getFilePath());
        detailVO.setFileSize(baseVO.getFileSize());
        detailVO.setFileType(baseVO.getFileType());
        detailVO.setCoverUrl(baseVO.getCoverUrl());
        detailVO.setCategoryId(baseVO.getCategoryId());
        detailVO.setCategoryName(baseVO.getCategoryName());
        detailVO.setUploaderId(baseVO.getUploaderId());
        detailVO.setUploaderName(baseVO.getUploaderName());
        detailVO.setStatus(baseVO.getStatus());
        detailVO.setRejectReason(baseVO.getRejectReason());
        detailVO.setReviewerId(baseVO.getReviewerId());
        detailVO.setReviewerName(baseVO.getReviewerName());
        detailVO.setVersion(baseVO.getVersion());
        detailVO.setViewCount(baseVO.getViewCount());
        detailVO.setLikeCount(baseVO.getLikeCount());
        detailVO.setCommentCount(baseVO.getCommentCount());
        detailVO.setDownloadCount(baseVO.getDownloadCount());
        detailVO.setTags(baseVO.getTags());
        detailVO.setSubmittedAt(baseVO.getSubmittedAt());
        detailVO.setReviewedAt(baseVO.getReviewedAt());
        detailVO.setPublishedAt(baseVO.getPublishedAt());
        detailVO.setCreatedAt(baseVO.getCreatedAt());
        detailVO.setUpdatedAt(baseVO.getUpdatedAt());
        detailVO.setFileUrl(fileUrl);
        detailVO.setPreviewUrl(previewUrl);
        detailVO.setLiked(liked);
        detailVO.setTextContent(textContent);

        // 填充AI处理数据
        try {
            Map<String, Object> aiStatus = audioProcessService.getAiStatus(resource.getId());
            detailVO.setTranscriptStatus((String) aiStatus.get("transcriptStatus"));
            detailVO.setSummaryStatus((String) aiStatus.get("summaryStatus"));

            Map<String, Object> transcriptData = audioProcessService.getTranscript(resource.getId());
            detailVO.setTranscriptText((String) transcriptData.get("transcriptText"));
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> segments = (List<Map<String, Object>>) transcriptData.get("segments");
            detailVO.setTranscriptSegments(segments);

            Map<String, Object> summaryData = audioProcessService.getSummary(resource.getId());
            detailVO.setAiSummary((String) summaryData.get("summaryText"));
            detailVO.setSummaryErrorMessage((String) summaryData.get("errorMessage"));
        } catch (Exception e) {
            log.warn("Failed to populate AI data for resource {}: {}", resource.getId(), e.getMessage());
        }

        return detailVO;
    }

    /**
     * 通知所有管理员
     */
    private void notifyAdmins(NotificationType type, String title, String message,
                               String targetType, Long targetId) {
        try {
            List<SysUser> admins = sysUserRepository.findByRole(UserRole.ADMIN);
            List<Long> adminIds = admins.stream()
                    .map(SysUser::getId)
                    .collect(Collectors.toList());
            if (!adminIds.isEmpty()) {
                notificationService.createNotificationForUsers(adminIds, type, title, message, targetType, targetId);
            }
        } catch (Exception e) {
            log.warn("Failed to notify admins: {}", e.getMessage());
        }
    }
}
