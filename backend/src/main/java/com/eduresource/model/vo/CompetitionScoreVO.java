package com.eduresource.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CompetitionScoreVO {
    private Long id;
    private Long submissionId;
    private Long judgeId;
    private String judgeName;
    private java.math.BigDecimal score;
    private String comment;
    private LocalDateTime createdAt;
}
