package com.eduresource.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkUpdateRequest {

    private String title;

    private String description;

    private Long categoryId;

    private List<Long> tagIds;

    private String workType;
}
