package com.eduresource.model.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.time.LocalDateTime;

@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class CompetitionVO {
    private Long id;
    private String title;
    private String description;
    private String coverUrl;
    private String startTime;
    private String endTime;
    private String status;
    private Long createdBy;
    private Long submissionCount;
    private Long judgeCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
