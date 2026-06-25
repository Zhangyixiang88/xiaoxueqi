package com.eduresource.model.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.time.LocalDateTime;
import java.util.List;

@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class ResourceVO {
    private Long id;
    private String title;
    private String description;
    private String filePath;
    private Long fileSize;
    private String fileType;
    private String fileUrl;
    private String previewUrl;
    private String coverUrl;
    private Long categoryId;
    private String categoryName;
    private Long uploaderId;
    private String uploaderName;
    private String status;
    private String rejectReason;
    private Long reviewerId;
    private String reviewerName;
    private Integer version;
    private Long viewCount;
    private Long likeCount;
    private Long commentCount;
    private Long downloadCount;
    private List<TagVO> tags;
    private LocalDateTime submittedAt;
    private LocalDateTime reviewedAt;
    private LocalDateTime publishedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
