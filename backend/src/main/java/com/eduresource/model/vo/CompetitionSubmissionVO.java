package com.eduresource.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CompetitionSubmissionVO {
    private Long id;
    private Long competitionId;
    private String projectName;
    private String description;
    private String videoUrl;
    private String teamMembers;
    private Integer lotteryNumber;
    private BigDecimal averageScore;
    private List<CompetitionScoreVO> scores;
    private LocalDateTime createdAt;
}
