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
public class WorkVO {
    private Long id;
    private String title;
    private String description;
    private String coverUrl;
    private Long categoryId;
    private String categoryName;
    private Long uploaderId;
    private String uploaderName;
    private String workType;
    private String status;
    private String rejectReason;
    private Integer version;
    private String previewUrl;
    private String fileType;
    private Long viewCount;
    private Long likeCount;
    private Long commentCount;
    private List<WorkFileVO> files;
    private List<TagVO> tags;
    private LocalDateTime submittedAt;
    private LocalDateTime reviewedAt;
    private LocalDateTime publishedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
