package com.eduresource.service;

import com.eduresource.exception.BusinessException;
import com.eduresource.exception.ErrorCode;
import com.eduresource.model.entity.Resource;
import com.eduresource.model.enums.ResourceStatus;
import com.eduresource.model.dto.PageResponse;
import com.eduresource.model.vo.ResourceVO;
import com.eduresource.model.vo.TagVO;
import com.eduresource.repository.ResourceRepository;
import com.eduresource.repository.ResourceTagRepository;
import com.eduresource.repository.SysTagRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ResourceStatusService {

    private final ResourceRepository resourceRepository;
    private final ResourceTagRepository resourceTagRepository;
    private final SysTagRepository sysTagRepository;

    @Transactional
    public ResourceVO claimResource(Long resourceId, Long reviewerId) {
        Resource resource = resourceRepository.findById(resourceId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        if (resource.getStatus() != ResourceStatus.PENDING_REVIEW) {
            throw new BusinessException(ErrorCode.REVIEW_LOCK_CONFLICT,
                    "资源状态不是待审核状态，当前状态：" + resource.getStatus());
        }

        resource.setStatus(ResourceStatus.UNDER_REVIEW);
        resource.setReviewerId(reviewerId);
        resource.setUpdatedAt(LocalDateTime.now());
        resourceRepository.save(resource);

        log.info("Resource {} claimed by reviewer {}", resourceId, reviewerId);
        return mapToVO(resource);
    }

    @Transactional
    public ResourceVO approveResource(Long resourceId, Long reviewerId) {
        Resource resource = resourceRepository.findById(resourceId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        if (resource.getStatus() != ResourceStatus.UNDER_REVIEW) {
            throw new BusinessException(ErrorCode.STATUS_ILLEGAL,
                    "只有审核中的资源才能审批通过，当前状态：" + resource.getStatus());
        }

        resource.setStatus(ResourceStatus.APPROVED);
        resource.setReviewedAt(LocalDateTime.now());
        resource.setUpdatedAt(LocalDateTime.now());
        resourceRepository.save(resource);

        log.info("Resource {} approved by reviewer {}", resourceId, reviewerId);
        return mapToVO(resource);
    }

    @Transactional
    public ResourceVO rejectResource(Long resourceId, Long reviewerId, String reason) {
        Resource resource = resourceRepository.findById(resourceId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        if (resource.getStatus() != ResourceStatus.UNDER_REVIEW) {
            throw new BusinessException(ErrorCode.STATUS_ILLEGAL,
                    "只有审核中的资源才能驳回，当前状态：" + resource.getStatus());
        }

        resource.setStatus(ResourceStatus.REJECTED);
        resource.setRejectReason(reason);
        resource.setReviewedAt(LocalDateTime.now());
        resource.setUpdatedAt(LocalDateTime.now());
        resourceRepository.save(resource);

        log.info("Resource {} rejected by reviewer {}: {}", resourceId, reviewerId, reason);
        return mapToVO(resource);
    }

    @Transactional
    public ResourceVO publishResource(Long resourceId) {
        Resource resource = resourceRepository.findById(resourceId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        if (resource.getStatus() != ResourceStatus.APPROVED) {
            throw new BusinessException(ErrorCode.STATUS_ILLEGAL,
                    "只有已审批的资源才能发布，当前状态：" + resource.getStatus());
        }

        resource.setStatus(ResourceStatus.PUBLISHED);
        resource.setPublishedAt(LocalDateTime.now());
        resource.setUpdatedAt(LocalDateTime.now());
        resourceRepository.save(resource);

        log.info("Resource {} published", resourceId);
        return mapToVO(resource);
    }

    public PageResponse<ResourceVO> getReviewQueue(int page, int size) {
        Page<Resource> resourcePage = resourceRepository.findPendingReviewQueue(
                PageRequest.of(page, size));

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
    public ResourceVO reviewResource(Long resourceId, String action, String reason, Long reviewerId) {
        Resource resource = resourceRepository.findById(resourceId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        switch (action.toUpperCase()) {
            case "CLAIM":
                if (resource.getStatus() != ResourceStatus.PENDING_REVIEW) {
                    throw new BusinessException(ErrorCode.REVIEW_LOCK_CONFLICT,
                            "资源状态不是待审核状态，当前状态：" + resource.getStatus());
                }
                return claimResource(resourceId, reviewerId);

            case "APPROVE":
                if (resource.getStatus() == ResourceStatus.PENDING_REVIEW) {
                    claimResource(resourceId, reviewerId);
                }
                return approveResource(resourceId, reviewerId);

            case "REJECT":
                if (resource.getStatus() == ResourceStatus.PENDING_REVIEW) {
                    claimResource(resourceId, reviewerId);
                }
                return rejectResource(resourceId, reviewerId, reason);

            case "PUBLISH":
                return publishResource(resourceId);

            default:
                throw new BusinessException(ErrorCode.STATUS_ILLEGAL,
                        "不支持的审核操作：" + action);
        }
    }

    private ResourceVO mapToVO(Resource resource) {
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
}
