package com.eduresource.model.entity;

import com.eduresource.model.enums.PptDesignStatus;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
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
@Table(name = "ppt_design")
@EntityListeners(AuditingEntityListener.class)
public class PptDesign {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @NotBlank
    @Size(max = 200)
    @Column(nullable = false, length = 200)
    private String title;

    private Integer pageCount;

    @Size(max = 50)
    @Column(length = 50)
    private String style;

    @Size(max = 500)
    @Column(length = 500)
    private String pptxPath;

    @Column(name = "work_ids", columnDefinition = "JSON")
    private String workIds;

    @Enumerated(EnumType.STRING)
    @Column(length = 50)
    @Builder.Default
    private PptDesignStatus status = PptDesignStatus.PENDING;

    @Column(columnDefinition = "TEXT")
    private String errorMessage;

    @CreatedDate
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    private LocalDateTime updatedAt;
}
