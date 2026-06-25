package com.eduresource.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SearchResultVO {
    private Long id;
    private String title;
    private String description;
    private String fileType;
    private String coverUrl;
    private String categoryName;
    private List<String> tags;
    private Map<String, List<String>> highlights;
    private List<Map<String, Object>> videoSegments;
    private Long viewCount;
    private LocalDateTime createdAt;
}
