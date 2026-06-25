package com.eduresource.model.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "work_file")
@EntityListeners(AuditingEntityListener.class)
public class WorkFile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "work_id", nullable = false)
    private Long workId;

    @NotBlank
    @Size(max = 500)
    @Column(nullable = false, length = 500)
    private String filePath;

    @Builder.Default
    private Long fileSize = 0L;

    @Size(max = 50)
    @Column(length = 50)
    private String fileType;

    @Builder.Default
    private Integer sortOrder = 0;

    @CreatedDate
    @Column(updatable = false)
    private LocalDateTime createdAt;
}
