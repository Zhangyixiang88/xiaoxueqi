package com.eduresource.repository;

import com.eduresource.model.entity.CompetitionLottery;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CompetitionLotteryRepository extends JpaRepository<CompetitionLottery, Long>, JpaSpecificationExecutor<CompetitionLottery> {

    Optional<CompetitionLottery> findBySubmissionId(Long submissionId);

    Optional<CompetitionLottery> findByLotteryNumber(Integer lotteryNumber);

    @Query("SELECT COALESCE(MAX(cl.lotteryNumber), 0) FROM CompetitionLottery cl")
    Integer findMaxLotteryNumber();
}
