package com.eduresource.model.dto;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResourceUpdateRequest {

    @Size(max = 200)
    private String title;

    private String description;

    private Long categoryId;

    private List<Long> tagIds;
}
