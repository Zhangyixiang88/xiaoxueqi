package com.eduresource.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CompetitionCreateRequest {

    @NotBlank
    @Size(max = 200)
    private String title;

    private String description;

    private String coverUrl;

    private String startTime;

    private String endTime;
}
