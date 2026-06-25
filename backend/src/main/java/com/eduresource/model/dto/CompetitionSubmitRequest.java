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
public class CompetitionSubmitRequest {

    @NotBlank
    @Size(max = 200)
    private String projectName;

    private String description;

    private String videoUrl;

    private String teamMembers;
}
