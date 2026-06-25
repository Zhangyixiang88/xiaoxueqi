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
@Table(name = "competition_submission", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"competition_id", "submitter_id"})
})
@EntityListeners(AuditingEntityListener.class)
public class CompetitionSubmission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "competition_id", nullable = false)
    private Long competitionId;

    @Column(name = "submitter_id", nullable = false)
    private Long submitterId;

    @NotBlank
    @Size(max = 200)
    @Column(name = "project_name", nullable = false, length = 200)
    private String projectName;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Size(max = 500)
    @Column(length = 500)
    private String videoUrl;

    @Column(name = "team_members", columnDefinition = "JSON")
    private String teamMembers;

    @CreatedDate
    @Column(updatable = false)
    private LocalDateTime createdAt;
}
