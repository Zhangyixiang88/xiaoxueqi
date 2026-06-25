package com.eduresource.controller;

import com.eduresource.model.dto.ApiResponse;
import com.eduresource.model.dto.CommentCreateRequest;
import com.eduresource.model.vo.CommentListVO;
import com.eduresource.model.vo.CommentVO;
import com.eduresource.security.SecurityUtils;
import com.eduresource.service.CommentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api/comments")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;
    private final SecurityUtils securityUtils;

    @PostMapping("/create")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<CommentVO> createComment(@Valid @RequestBody CommentCreateRequest request) {
        CommentVO vo = commentService.createComment(request);
        return ApiResponse.success(vo);
    }

    @GetMapping("/list")
    public ApiResponse<CommentListVO> listComments(
            @RequestParam String targetType,
            @RequestParam Long targetId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        CommentListVO vo = commentService.getComments(targetType, targetId, page, size);
        return ApiResponse.success(vo);
    }

    @GetMapping("/replies/{parentId}")
    public ApiResponse<CommentListVO> getReplies(
            @PathVariable Long parentId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        CommentListVO vo = commentService.getReplies(parentId, page, size);
        return ApiResponse.success(vo);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<Void> deleteComment(@PathVariable Long id) {
        commentService.deleteComment(id);
        return ApiResponse.success(null);
    }
}
