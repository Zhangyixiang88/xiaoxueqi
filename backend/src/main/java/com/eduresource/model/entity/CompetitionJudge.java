package com.eduresource.model.entity;

import jakarta.persistence.*;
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
@Table(name = "competition_judge", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"competition_id", "judge_id"})
})
@EntityListeners(AuditingEntityListener.class)
public class CompetitionJudge {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "competition_id", nullable = false)
    private Long competitionId;

    @Column(name = "judge_id", nullable = false)
    private Long judgeId;

    @CreatedDate
    @Column(updatable = false)
    private LocalDateTime assignedAt;
}
