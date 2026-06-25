package com.eduresource.service;

import com.eduresource.exception.BusinessException;
import com.eduresource.exception.ErrorCode;
import com.eduresource.model.dto.CommentCreateRequest;
import com.eduresource.model.dto.PageResponse;
import com.eduresource.model.entity.Comment;
import com.eduresource.model.entity.SysUser;
import com.eduresource.model.enums.CommentTargetType;
import com.eduresource.model.vo.CommentListVO;
import com.eduresource.model.vo.CommentVO;
import com.eduresource.repository.CommentRepository;
import com.eduresource.repository.ResourceRepository;
import com.eduresource.repository.SysUserRepository;
import com.eduresource.repository.WorkRepository;
import com.eduresource.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CommentService {

    private final CommentRepository commentRepository;
    private final SysUserRepository sysUserRepository;
    private final ResourceRepository resourceRepository;
    private final WorkRepository workRepository;
    private final SecurityUtils securityUtils;

    @Transactional
    public CommentVO createComment(CommentCreateRequest request) {
        Long currentUserId = securityUtils.getCurrentUserId();
        if (currentUserId == null) {
            throw new BusinessException(ErrorCode.TOKEN_EXPIRED);
        }

        String content = request.getContent();
        if (content == null || content.trim().isEmpty()) {
            throw new BusinessException(ErrorCode.STATUS_ILLEGAL, "评论内容不能为空");
        }
        if (content.length() > 1000) {
            throw new BusinessException(ErrorCode.STATUS_ILLEGAL, "评论内容不能超过1000个字符");
        }

        CommentTargetType targetType;
        try {
            targetType = CommentTargetType.valueOf(request.getTargetType().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.STATUS_ILLEGAL, "无效的目标类型：" + request.getTargetType());
        }

        if (request.getParentId() != null) {
            Comment parent = commentRepository.findById(request.getParentId())
                    .orElseThrow(() -> new BusinessException(ErrorCode.COMMENT_NOT_FOUND));

            if (parent.getParentId() != null) {
                throw new BusinessException(ErrorCode.STATUS_ILLEGAL, "最多支持两级评论，无法回复子评论");
            }

            if (!parent.getTargetType().equals(targetType) || !parent.getTargetId().equals(request.getTargetId())) {
                throw new BusinessException(ErrorCode.STATUS_ILLEGAL, "父评论不属于同一目标");
            }
        }

        Comment comment = Comment.builder()
                .content(content.trim())
                .userId(currentUserId)
                .targetType(targetType)
                .targetId(request.getTargetId())
                .parentId(request.getParentId())
                .isDeleted(false)
                .build();

        comment = commentRepository.save(comment);

        incrementCommentCount(targetType, request.getTargetId());

        log.info("Comment created: id={}, targetType={}, targetId={}", comment.getId(), targetType, request.getTargetId());
        return mapToVO(comment);
    }

    public CommentListVO getComments(String targetType, Long targetId, int page, int size) {
        CommentTargetType tt;
        try {
            tt = CommentTargetType.valueOf(targetType.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.STATUS_ILLEGAL, "无效的目标类型：" + targetType);
        }

        Page<Comment> commentPage = commentRepository.findByTargetTypeAndTargetIdAndParentIdIsNull(
                tt, targetId,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));

        List<CommentVO> vos = commentPage.getContent().stream()
                .map(comment -> {
                    CommentVO vo = mapToVO(comment);

                    List<Comment> replies = commentRepository.findByParentId(comment.getId());
                    long totalReplyCount = replies.size();
                    vo.setReplyCount((int) totalReplyCount);

                    List<CommentVO> firstReplies = replies.stream()
                            .limit(3)
                            .map(this::mapToVO)
                            .collect(Collectors.toList());
                    vo.setReplies(firstReplies);

                    return vo;
                })
                .collect(Collectors.toList());

        return CommentListVO.builder()
                .content(vos)
                .totalElements(commentPage.getTotalElements())
                .totalPages(commentPage.getTotalPages())
                .number(page)
                .size(size)
                .build();
    }

    public CommentListVO getReplies(Long parentId, int page, int size) {
        Comment parent = commentRepository.findById(parentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.COMMENT_NOT_FOUND));

        if (parent.getParentId() != null) {
            throw new BusinessException(ErrorCode.STATUS_ILLEGAL, "该评论不是顶级评论，没有回复列表");
        }

        Page<Comment> replyPage = commentRepository.findByParentIdOrderByCreatedAtAsc(
                parentId, PageRequest.of(page, size));

        List<CommentVO> vos = replyPage.getContent().stream()
                .map(this::mapToVO)
                .collect(Collectors.toList());

        return CommentListVO.builder()
                .content(vos)
                .totalElements(replyPage.getTotalElements())
                .totalPages(replyPage.getTotalPages())
                .number(page)
                .size(size)
                .build();
    }

    @Transactional
    public void deleteComment(Long id) {
        Comment comment = commentRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.COMMENT_NOT_FOUND));

        Long currentUserId = securityUtils.getCurrentUserId();
        if (currentUserId == null) {
            throw new BusinessException(ErrorCode.TOKEN_EXPIRED);
        }

        if (!comment.getUserId().equals(currentUserId)) {
            String role = securityUtils.getCurrentUserRole();
            if (!"ROLE_ADMIN".equals(role)) {
                throw new BusinessException(ErrorCode.ACCESS_DENIED);
            }
        }

        comment.setIsDeleted(true);
        commentRepository.save(comment);

        log.info("Comment {} soft deleted", id);
    }

    @Transactional
    public void incrementCommentCount(CommentTargetType targetType, Long targetId) {
        switch (targetType) {
            case RESOURCE:
                resourceRepository.findById(targetId).ifPresent(resource -> {
                    resource.setCommentCount(resource.getCommentCount() + 1);
                    resourceRepository.save(resource);
                });
                break;
            case WORK:
                workRepository.findById(targetId).ifPresent(work -> {
                    work.setCommentCount(work.getCommentCount() + 1);
                    workRepository.save(work);
                });
                break;
        }
    }

    private CommentVO mapToVO(Comment comment) {
        SysUser user = sysUserRepository.findById(comment.getUserId()).orElse(null);
        String username = user != null ? user.getNickname() : null;
        String userAvatar = user != null ? user.getAvatar() : null;

        return CommentVO.builder()
                .id(comment.getId())
                .content(comment.getContent())
                .userId(comment.getUserId())
                .username(username)
                .userAvatar(userAvatar)
                .targetType(comment.getTargetType().name())
                .targetId(comment.getTargetId())
                .parentId(comment.getParentId())
                .isDeleted(comment.getIsDeleted())
                .replies(Collections.emptyList())
                .replyCount(0)
                .createdAt(comment.getCreatedAt())
                .build();
    }
}
