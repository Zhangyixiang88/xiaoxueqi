package com.eduresource.repository;

import com.eduresource.model.entity.CompetitionScore;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CompetitionScoreRepository extends JpaRepository<CompetitionScore, Long>, JpaSpecificationExecutor<CompetitionScore> {

    List<CompetitionScore> findBySubmissionId(Long submissionId);

    List<CompetitionScore> findByJudgeId(Long judgeId);

    Optional<CompetitionScore> findBySubmissionIdAndJudgeId(Long submissionId, Long judgeId);

    @Query("SELECT cs.submissionId, AVG(cs.score), MAX(cs.score), MIN(cs.score), COUNT(cs) FROM CompetitionScore cs WHERE cs.submissionId IN :submissionIds GROUP BY cs.submissionId")
    List<Object[]> findScoreStatsBySubmissionIds(@Param("submissionIds") List<Long> submissionIds);
}
