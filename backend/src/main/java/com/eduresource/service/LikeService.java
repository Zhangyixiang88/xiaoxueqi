package com.eduresource.service;

import com.eduresource.exception.BusinessException;
import com.eduresource.exception.ErrorCode;
import com.eduresource.model.dto.LikeToggleRequest;
import com.eduresource.model.entity.LikeRecord;
import com.eduresource.model.enums.CommentTargetType;
import com.eduresource.model.vo.LikeCountVO;
import com.eduresource.model.vo.LikeStatusVO;
import com.eduresource.repository.LikeRecordRepository;
import com.eduresource.repository.ResourceRepository;
import com.eduresource.repository.WorkRepository;
import com.eduresource.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class LikeService {

    private final LikeRecordRepository likeRecordRepository;
    private final ResourceRepository resourceRepository;
    private final WorkRepository workRepository;
    private final SecurityUtils securityUtils;

    @Transactional
    public LikeStatusVO toggleLike(LikeToggleRequest request) {
        Long currentUserId = securityUtils.getCurrentUserId();
        if (currentUserId == null) {
            throw new BusinessException(ErrorCode.TOKEN_EXPIRED);
        }

        CommentTargetType targetType;
        try {
            targetType = CommentTargetType.valueOf(request.getTargetType().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.STATUS_ILLEGAL, "无效的目标类型：" + request.getTargetType());
        }

        Optional<LikeRecord> existingLike = likeRecordRepository.findByUserIdAndTargetTypeAndTargetId(
                currentUserId, targetType, request.getTargetId());

        if (existingLike.isPresent()) {
            likeRecordRepository.delete(existingLike.get());
            decrementTargetLikeCount(targetType, request.getTargetId());

            long count = likeRecordRepository.countByTarget(targetType, request.getTargetId());
            return LikeStatusVO.builder()
                    .liked(false)
                    .likeCount(count)
                    .build();
        } else {
            LikeRecord likeRecord = LikeRecord.builder()
                    .userId(currentUserId)
                    .targetType(targetType)
                    .targetId(request.getTargetId())
                    .build();

            try {
                likeRecordRepository.save(likeRecord);
            } catch (DataIntegrityViolationException e) {
                likeRecordRepository.findByUserIdAndTargetTypeAndTargetId(
                        currentUserId, targetType, request.getTargetId())
                        .ifPresent(likeRecordRepository::delete);
                throw new BusinessException(ErrorCode.ALREADY_LIKED);
            }

            incrementTargetLikeCount(targetType, request.getTargetId());

            long count = likeRecordRepository.countByTarget(targetType, request.getTargetId());
            log.info("Like toggled on: targetType={}, targetId={}, userId={}", targetType, request.getTargetId(), currentUserId);
            return LikeStatusVO.builder()
                    .liked(true)
                    .likeCount(count)
                    .build();
        }
    }

    public LikeStatusVO getLikeStatus(String targetType, Long targetId) {
        CommentTargetType tt;
        try {
            tt = CommentTargetType.valueOf(targetType.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.STATUS_ILLEGAL, "无效的目标类型：" + targetType);
        }

        Long currentUserId = securityUtils.getCurrentUserId();
        long count = likeRecordRepository.countByTarget(tt, targetId);

        if (currentUserId != null) {
            boolean liked = likeRecordRepository.existsByUserIdAndTargetTypeAndTargetId(
                    currentUserId, tt, targetId);
            return LikeStatusVO.builder()
                    .liked(liked)
                    .likeCount(count)
                    .build();
        }

        return LikeStatusVO.builder()
                .liked(false)
                .likeCount(count)
                .build();
    }

    public LikeCountVO getLikeCount(String targetType, Long targetId) {
        CommentTargetType tt;
        try {
            tt = CommentTargetType.valueOf(targetType.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.STATUS_ILLEGAL, "无效的目标类型：" + targetType);
        }

        long count = likeRecordRepository.countByTarget(tt, targetId);
        return LikeCountVO.builder()
                .likeCount(count)
                .build();
    }

    private void incrementTargetLikeCount(CommentTargetType targetType, Long targetId) {
        switch (targetType) {
            case RESOURCE:
                resourceRepository.findById(targetId).ifPresent(resource -> {
                    resource.setLikeCount(resource.getLikeCount() + 1);
                    resourceRepository.save(resource);
                });
                break;
            case WORK:
                workRepository.findById(targetId).ifPresent(work -> {
                    work.setLikeCount(work.getLikeCount() + 1);
                    workRepository.save(work);
                });
                break;
        }
    }

    private void decrementTargetLikeCount(CommentTargetType targetType, Long targetId) {
        switch (targetType) {
            case RESOURCE:
                resourceRepository.findById(targetId).ifPresent(resource -> {
                    if (resource.getLikeCount() > 0) {
                        resource.setLikeCount(resource.getLikeCount() - 1);
                        resourceRepository.save(resource);
                    }
                });
                break;
            case WORK:
                workRepository.findById(targetId).ifPresent(work -> {
                    if (work.getLikeCount() > 0) {
                        work.setLikeCount(work.getLikeCount() - 1);
                        workRepository.save(work);
                    }
                });
                break;
        }
    }
}
