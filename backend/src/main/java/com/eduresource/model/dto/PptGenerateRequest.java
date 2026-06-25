package com.eduresource.model.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PptGenerateRequest {

    @NotBlank
    private String title;

    private List<Long> workIds;

    @Min(1)
    private Integer pageCount;

    private String style;
}
