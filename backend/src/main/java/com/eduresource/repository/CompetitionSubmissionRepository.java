package com.eduresource.repository;

import com.eduresource.model.entity.CompetitionSubmission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CompetitionSubmissionRepository extends JpaRepository<CompetitionSubmission, Long>, JpaSpecificationExecutor<CompetitionSubmission> {

    List<CompetitionSubmission> findByCompetitionId(Long competitionId);

    List<CompetitionSubmission> findBySubmitterId(Long submitterId);

    Optional<CompetitionSubmission> findByCompetitionIdAndSubmitterId(Long competitionId, Long submitterId);

    boolean existsByCompetitionIdAndSubmitterId(Long competitionId, Long submitterId);

    @Query("SELECT COUNT(cs) FROM CompetitionSubmission cs WHERE cs.competitionId = :competitionId")
    long countByCompetition(@Param("competitionId") Long competitionId);
}
