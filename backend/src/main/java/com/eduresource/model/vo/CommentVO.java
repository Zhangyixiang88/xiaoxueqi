package com.eduresource.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommentVO {
    private Long id;
    private String content;
    private Long userId;
    private String username;
    private String userAvatar;
    private String targetType;
    private Long targetId;
    private Long parentId;
    private Boolean isDeleted;
    private List<CommentVO> replies;
    private int replyCount;
    private LocalDateTime createdAt;
}
