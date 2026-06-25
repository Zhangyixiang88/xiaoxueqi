package com.eduresource.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TranscriptVO {
    private Long id;
    private Long resourceId;
    private String transcriptText;
    private String segments;
    private String status;
}
