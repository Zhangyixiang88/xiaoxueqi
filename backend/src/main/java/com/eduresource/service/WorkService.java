package com.eduresource.service;

import com.eduresource.exception.BusinessException;
import com.eduresource.exception.ErrorCode;
import com.eduresource.model.dto.PageResponse;
import com.eduresource.model.dto.WorkCreateRequest;
import com.eduresource.model.dto.WorkUpdateRequest;
import com.eduresource.model.entity.SysCategory;
import com.eduresource.model.entity.SysTag;
import com.eduresource.model.entity.SysUser;
import com.eduresource.model.entity.Work;
import com.eduresource.model.entity.WorkFile;
import com.eduresource.model.entity.WorkTag;
import com.eduresource.model.enums.CommentTargetType;
import com.eduresource.model.enums.ResourceStatus;
import com.eduresource.model.enums.WorkType;
import com.eduresource.model.vo.TagVO;
import com.eduresource.model.vo.WorkDetailVO;
import com.eduresource.model.vo.WorkFileVO;
import com.eduresource.model.vo.WorkVO;
import com.eduresource.repository.LikeRecordRepository;
import com.eduresource.repository.SysCategoryRepository;
import com.eduresource.repository.SysTagRepository;
import com.eduresource.repository.SysUserRepository;
import com.eduresource.repository.WorkFileRepository;
import com.eduresource.repository.WorkRepository;
import com.eduresource.repository.WorkTagRepository;
import com.eduresource.security.SecurityUtils;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class WorkService {

    private final WorkRepository workRepository;
    private final WorkFileRepository workFileRepository;
    private final WorkTagRepository workTagRepository;
    private final SysTagRepository sysTagRepository;
    private final SysCategoryRepository sysCategoryRepository;
    private final SysUserRepository sysUserRepository;
    private final FileProcessService fileProcessService;
    private final LikeRecordRepository likeRecordRepository;
    private final SecurityUtils securityUtils;

    @Transactional
    public WorkVO createWork(WorkCreateRequest request, List<MultipartFile> files, Long uploaderId) {
        ResourceStatus initialStatus;
        try {
            initialStatus = ResourceStatus.valueOf(request.getStatus().toUpperCase());
        } catch (IllegalArgumentException e) {
            initialStatus = ResourceStatus.DRAFT;
        }

        WorkType workType;
        try {
            workType = WorkType.valueOf(request.getWorkType().toUpperCase());
        } catch (IllegalArgumentException e) {
            workType = WorkType.OTHER;
        }

        Work work = Work.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .categoryId(request.getCategoryId())
                .uploaderId(uploaderId)
                .workType(workType)
                .status(initialStatus)
                .version(1)
                .build();

        work = workRepository.save(work);

        if (files != null && !files.isEmpty()) {
            String module = "works";
            int sortOrder = 0;
            for (MultipartFile file : files) {
                if (file != null && !file.isEmpty()) {
                    Map<String, Object> fileInfo = fileProcessService.uploadFile(file, module);
                    WorkFile workFile = WorkFile.builder()
                            .workId(work.getId())
                            .filePath((String) fileInfo.get("path"))
                            .fileSize((Long) fileInfo.get("size"))
                            .fileType((String) fileInfo.get("type"))
                            .sortOrder(sortOrder++)
                            .build();
                    workFileRepository.save(workFile);
                }
            }
        }

        Long savedWorkId = work.getId();
        if (request.getTagIds() != null && !request.getTagIds().isEmpty()) {
            List<WorkTag> workTags = request.getTagIds().stream()
                    .map(tagId -> WorkTag.builder()
                            .workId(savedWorkId)
                            .tagId(tagId)
                            .build())
                    .collect(Collectors.toList());
            workTagRepository.saveAll(workTags);
        }

        log.info("Work created: id={}, title={}, uploaderId={}", work.getId(), work.getTitle(), uploaderId);
        return mapToVO(work);
    }

    public WorkDetailVO getWorkById(Long id) {
        Work work = workRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.WORK_NOT_FOUND));

        Long currentUserId = securityUtils.getCurrentUserId();
        boolean liked = false;
        if (currentUserId != null) {
            liked = likeRecordRepository.existsByUserIdAndTargetTypeAndTargetId(
                    currentUserId, CommentTargetType.WORK, id);
        }

        return mapToDetailVO(work, liked);
    }

    public PageResponse<WorkVO> listWorks(ResourceStatus status, Long categoryId, WorkType workType, int page, int size) {
        String currentUserRole = securityUtils.getCurrentUserRole();
        boolean isAdmin = "ROLE_ADMIN".equals(currentUserRole);

        Specification<Work> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            } else if (!isAdmin) {
                predicates.add(cb.equal(root.get("status"), ResourceStatus.PUBLISHED));
            }

            if (categoryId != null) {
                predicates.add(cb.equal(root.get("categoryId"), categoryId));
            }

            if (workType != null) {
                predicates.add(cb.equal(root.get("workType"), workType));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<Work> workPage = workRepository.findAll(spec,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));

        List<WorkVO> vos = workPage.getContent().stream()
                .map(this::mapToVO)
                .collect(Collectors.toList());

        return PageResponse.<WorkVO>builder()
                .content(vos)
                .totalElements(workPage.getTotalElements())
                .totalPages(workPage.getTotalPages())
                .number(page)
                .size(size)
                .build();
    }

    @Transactional
    public WorkVO submitWork(Long id) {
        Work work = workRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.WORK_NOT_FOUND));

        if (work.getStatus() != ResourceStatus.DRAFT) {
            throw new BusinessException(ErrorCode.STATUS_ILLEGAL,
                    "只有草稿状态的作品才能提交，当前状态：" + work.getStatus());
        }

        work.setStatus(ResourceStatus.PENDING_REVIEW);
        work.setSubmittedAt(LocalDateTime.now());
        work.setUpdatedAt(LocalDateTime.now());
        workRepository.save(work);

        log.info("Work {} submitted for review", id);
        return mapToVO(work);
    }

    @Transactional
    public WorkVO resubmitWork(Long id, WorkUpdateRequest request) {
        Work work = workRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.WORK_NOT_FOUND));

        if (work.getStatus() != ResourceStatus.REJECTED) {
            throw new BusinessException(ErrorCode.STATUS_ILLEGAL,
                    "只有被驳回的作品才能重新提交，当前状态：" + work.getStatus());
        }

        if (request.getTitle() != null) {
            work.setTitle(request.getTitle());
        }
        if (request.getDescription() != null) {
            work.setDescription(request.getDescription());
        }
        if (request.getCategoryId() != null) {
            work.setCategoryId(request.getCategoryId());
        }
        if (request.getWorkType() != null) {
            try {
                work.setWorkType(WorkType.valueOf(request.getWorkType().toUpperCase()));
            } catch (IllegalArgumentException ignored) {
            }
        }

        work.setStatus(ResourceStatus.PENDING_REVIEW);
        work.setVersion(work.getVersion() + 1);
        work.setRejectReason(null);
        work.setSubmittedAt(LocalDateTime.now());
        work.setUpdatedAt(LocalDateTime.now());
        workRepository.save(work);

        if (request.getTagIds() != null) {
            workTagRepository.deleteByWorkId(id);
            List<WorkTag> workTags = request.getTagIds().stream()
                    .map(tagId -> WorkTag.builder()
                            .workId(work.getId())
                            .tagId(tagId)
                            .build())
                    .collect(Collectors.toList());
            workTagRepository.saveAll(workTags);
        }

        log.info("Work {} resubmitted for review, version {}", id, work.getVersion());
        return mapToVO(work);
    }

    @Transactional
    public void deleteWork(Long id) {
        Work work = workRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.WORK_NOT_FOUND));

        Long currentUserId = securityUtils.getCurrentUserId();
        if (!work.getUploaderId().equals(currentUserId)) {
            String role = securityUtils.getCurrentUserRole();
            if (!"ROLE_ADMIN".equals(role)) {
                throw new BusinessException(ErrorCode.ACCESS_DENIED);
            }
        }

        work.setStatus(ResourceStatus.DELETED);
        work.setDeletedAt(LocalDateTime.now());
        work.setUpdatedAt(LocalDateTime.now());
        workRepository.save(work);

        log.info("Work {} soft deleted", id);
    }

    @Transactional
    public WorkVO updateWork(Long id, WorkUpdateRequest request) {
        Work work = workRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.WORK_NOT_FOUND));

        Long currentUserId = securityUtils.getCurrentUserId();
        if (!work.getUploaderId().equals(currentUserId)) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }

        if (request.getTitle() != null) {
            work.setTitle(request.getTitle());
        }
        if (request.getDescription() != null) {
            work.setDescription(request.getDescription());
        }
        if (request.getCategoryId() != null) {
            work.setCategoryId(request.getCategoryId());
        }
        if (request.getWorkType() != null) {
            try {
                work.setWorkType(WorkType.valueOf(request.getWorkType().toUpperCase()));
            } catch (IllegalArgumentException ignored) {
            }
        }

        work.setUpdatedAt(LocalDateTime.now());
        workRepository.save(work);

        if (request.getTagIds() != null) {
            workTagRepository.deleteByWorkId(id);
            List<WorkTag> workTags = request.getTagIds().stream()
                    .map(tagId -> WorkTag.builder()
                            .workId(work.getId())
                            .tagId(tagId)
                            .build())
                    .collect(Collectors.toList());
            workTagRepository.saveAll(workTags);
        }

        log.info("Work {} updated", id);
        return mapToVO(work);
    }

    @Transactional
    public WorkVO approveWork(Long workId, Long reviewerId) {
        Work work = workRepository.findById(workId)
                .orElseThrow(() -> new BusinessException(ErrorCode.WORK_NOT_FOUND));

        if (work.getStatus() != ResourceStatus.UNDER_REVIEW) {
            throw new BusinessException(ErrorCode.STATUS_ILLEGAL,
                    "只有审核中的作品才能审批通过，当前状态：" + work.getStatus());
        }

        work.setStatus(ResourceStatus.APPROVED);
        work.setReviewedAt(LocalDateTime.now());
        work.setUpdatedAt(LocalDateTime.now());
        workRepository.save(work);

        log.info("Work {} approved by reviewer {}", workId, reviewerId);
        return mapToVO(work);
    }

    @Transactional
    public WorkVO rejectWork(Long workId, Long reviewerId, String reason) {
        Work work = workRepository.findById(workId)
                .orElseThrow(() -> new BusinessException(ErrorCode.WORK_NOT_FOUND));

        if (work.getStatus() != ResourceStatus.UNDER_REVIEW) {
            throw new BusinessException(ErrorCode.STATUS_ILLEGAL,
                    "只有审核中的作品才能驳回，当前状态：" + work.getStatus());
        }

        work.setStatus(ResourceStatus.REJECTED);
        work.setRejectReason(reason);
        work.setReviewedAt(LocalDateTime.now());
        work.setUpdatedAt(LocalDateTime.now());
        workRepository.save(work);

        log.info("Work {} rejected by reviewer {}: {}", workId, reviewerId, reason);
        return mapToVO(work);
    }

    @Transactional
    public WorkVO publishWork(Long workId) {
        Work work = workRepository.findById(workId)
                .orElseThrow(() -> new BusinessException(ErrorCode.WORK_NOT_FOUND));

        if (work.getStatus() != ResourceStatus.APPROVED) {
            throw new BusinessException(ErrorCode.STATUS_ILLEGAL,
                    "只有已审批的作品才能发布，当前状态：" + work.getStatus());
        }

        work.setStatus(ResourceStatus.PUBLISHED);
        work.setPublishedAt(LocalDateTime.now());
        work.setUpdatedAt(LocalDateTime.now());
        workRepository.save(work);

        log.info("Work {} published", workId);
        return mapToVO(work);
    }

    @Transactional
    public WorkVO claimWork(Long workId, Long reviewerId) {
        Work work = workRepository.findById(workId)
                .orElseThrow(() -> new BusinessException(ErrorCode.WORK_NOT_FOUND));

        if (work.getStatus() != ResourceStatus.PENDING_REVIEW) {
            throw new BusinessException(ErrorCode.REVIEW_LOCK_CONFLICT,
                    "作品状态不是待审核状态，当前状态：" + work.getStatus());
        }

        work.setStatus(ResourceStatus.UNDER_REVIEW);
        work.setReviewerId(reviewerId);
        work.setUpdatedAt(LocalDateTime.now());
        workRepository.save(work);

        log.info("Work {} claimed by reviewer {}", workId, reviewerId);
        return mapToVO(work);
    }

    public PageResponse<WorkVO> getUserWorks(Long userId, int page, int size) {
        Page<Work> workPage = workRepository.findByUploaderId(userId,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));

        List<WorkVO> vos = workPage.getContent().stream()
                .map(this::mapToVO)
                .collect(Collectors.toList());

        return PageResponse.<WorkVO>builder()
                .content(vos)
                .totalElements(workPage.getTotalElements())
                .totalPages(workPage.getTotalPages())
                .number(page)
                .size(size)
                .build();
    }

    public PageResponse<WorkVO> getReviewQueue(int page, int size) {
        Page<Work> workPage = workRepository.findPendingReviewQueue(
                PageRequest.of(page, size));

        List<WorkVO> vos = workPage.getContent().stream()
                .map(this::mapToVO)
                .collect(Collectors.toList());

        return PageResponse.<WorkVO>builder()
                .content(vos)
                .totalElements(workPage.getTotalElements())
                .totalPages(workPage.getTotalPages())
                .number(page)
                .size(size)
                .build();
    }

    public List<WorkVO> getTopWorks(int limit) {
        List<Work> works = workRepository.findTopByViewCount(PageRequest.of(0, limit));
        return works.stream()
                .map(this::mapToVO)
                .collect(Collectors.toList());
    }

    private WorkVO mapToVO(Work work) {
        String categoryName = null;
        if (work.getCategoryId() != null) {
            categoryName = sysCategoryRepository.findById(work.getCategoryId())
                    .map(SysCategory::getName)
                    .orElse(null);
        }

        SysUser uploader = sysUserRepository.findById(work.getUploaderId()).orElse(null);
        String uploaderName = uploader != null ? uploader.getNickname() : null;

        List<TagVO> tags = workTagRepository.findByWorkId(work.getId()).stream()
                .map(wt -> sysTagRepository.findById(wt.getTagId())
                        .map(tag -> TagVO.builder()
                                .id(tag.getId())
                                .name(tag.getName())
                                .majorCategory(tag.getMajorCategory().name())
                                .build())
                        .orElse(null))
                .filter(tag -> tag != null)
                .collect(Collectors.toList());

        List<WorkFileVO> files = workFileRepository.findByWorkIdOrderBySortOrderAsc(work.getId()).stream()
                .map(wf -> WorkFileVO.builder()
                        .id(wf.getId())
                        .workId(wf.getWorkId())
                        .filePath(wf.getFilePath())
                        .fileSize(wf.getFileSize())
                        .fileType(wf.getFileType())
                        .sortOrder(wf.getSortOrder())
                        .build())
                .collect(Collectors.toList());

        return WorkVO.builder()
                .id(work.getId())
                .title(work.getTitle())
                .description(work.getDescription())
                .coverUrl(work.getCoverUrl())
                .categoryId(work.getCategoryId())
                .categoryName(categoryName)
                .uploaderId(work.getUploaderId())
                .uploaderName(uploaderName)
                .workType(work.getWorkType().name())
                .status(work.getStatus().name())
                .rejectReason(work.getRejectReason())
                .version(work.getVersion())
                .viewCount(work.getViewCount())
                .likeCount(work.getLikeCount())
                .commentCount(work.getCommentCount())
                .files(files)
                .tags(tags)
                .submittedAt(work.getSubmittedAt())
                .reviewedAt(work.getReviewedAt())
                .publishedAt(work.getPublishedAt())
                .createdAt(work.getCreatedAt())
                .updatedAt(work.getUpdatedAt())
                .build();
    }

    private WorkDetailVO mapToDetailVO(Work work, boolean liked) {
        WorkVO baseVO = mapToVO(work);

        return WorkDetailVO.builder()
                .id(baseVO.getId())
                .title(baseVO.getTitle())
                .description(baseVO.getDescription())
                .coverUrl(baseVO.getCoverUrl())
                .categoryId(baseVO.getCategoryId())
                .categoryName(baseVO.getCategoryName())
                .uploaderId(baseVO.getUploaderId())
                .uploaderName(baseVO.getUploaderName())
                .workType(baseVO.getWorkType())
                .status(baseVO.getStatus())
                .rejectReason(baseVO.getRejectReason())
                .version(baseVO.getVersion())
                .viewCount(baseVO.getViewCount())
                .likeCount(baseVO.getLikeCount())
                .commentCount(baseVO.getCommentCount())
                .files(baseVO.getFiles())
                .tags(baseVO.getTags())
                .submittedAt(baseVO.getSubmittedAt())
                .reviewedAt(baseVO.getReviewedAt())
                .publishedAt(baseVO.getPublishedAt())
                .createdAt(baseVO.getCreatedAt())
                .updatedAt(baseVO.getUpdatedAt())
                .liked(liked)
                .build();
    }
}
