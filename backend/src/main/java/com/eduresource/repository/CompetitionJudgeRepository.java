package com.eduresource.repository;

import com.eduresource.model.entity.CompetitionJudge;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CompetitionJudgeRepository extends JpaRepository<CompetitionJudge, Long>, JpaSpecificationExecutor<CompetitionJudge> {

    List<CompetitionJudge> findByCompetitionId(Long competitionId);

    List<CompetitionJudge> findByJudgeId(Long judgeId);

    Optional<CompetitionJudge> findByCompetitionIdAndJudgeId(Long competitionId, Long judgeId);

    boolean existsByCompetitionIdAndJudgeId(Long competitionId, Long judgeId);
}
