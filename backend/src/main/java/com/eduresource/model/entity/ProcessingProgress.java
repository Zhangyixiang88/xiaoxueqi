package com.eduresource.model.entity;

import com.eduresource.model.enums.ProcessStage;
import com.eduresource.model.enums.StageStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "processing_progress",
       uniqueConstraints = @UniqueConstraint(columnNames = {"resource_id", "stage"}))
@EntityListeners(AuditingEntityListener.class)
public class ProcessingProgress {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "resource_id", nullable = false)
    private Long resourceId;

    @Enumerated(EnumType.STRING)
    @Column(length = 30, nullable = false)
    private ProcessStage stage;

    @Enumerated(EnumType.STRING)
    @Column(name = "stage_status", length = 15)
    @Builder.Default
    private StageStatus stageStatus = StageStatus.PENDING;

    @Column(name = "progress_percent")
    @Builder.Default
    private Integer progressPercent = 0;

    @Column(name = "estimated_remaining_seconds")
    @Builder.Default
    private Long estimatedRemainingSeconds = 0L;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "stage_order")
    @Builder.Default
    private Integer stageOrder = 0;

    @Column(name = "started_at")
    private LocalDateTime startedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @CreatedDate
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    private LocalDateTime updatedAt;
}
