package com.eduresource.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResourceSummaryVO {
    private Long id;
    private Long resourceId;
    private String summaryText;
    private String status;
    private String errorMessage;
}
