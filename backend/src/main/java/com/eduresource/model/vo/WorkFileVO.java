package com.eduresource.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkFileVO {
    private Long id;
    private Long workId;
    private String filePath;
    private Long fileSize;
    private String fileType;
    private Integer sortOrder;
}
