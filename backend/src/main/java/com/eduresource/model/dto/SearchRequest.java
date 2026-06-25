package com.eduresource.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SearchRequest {

    private String keyword;

    private Long categoryId;

    private Long tagId;

    private String fileType;

    @Builder.Default
    private int page = 0;

    @Builder.Default
    private int size = 20;
}
