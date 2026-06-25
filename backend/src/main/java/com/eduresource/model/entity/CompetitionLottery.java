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
@Table(name = "competition_lottery", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"lottery_number"})
})
@EntityListeners(AuditingEntityListener.class)
public class CompetitionLottery {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "submission_id", nullable = false, unique = true)
    private Long submissionId;

    @Column(name = "lottery_number", nullable = false)
    private Integer lotteryNumber;

    @CreatedDate
    @Column(updatable = false)
    private LocalDateTime createdAt;
}
