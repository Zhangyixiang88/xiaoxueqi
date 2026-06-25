package com.eduresource.repository;

import com.eduresource.model.entity.ProcessingProgress;
import com.eduresource.model.enums.ProcessStage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProcessingProgressRepository extends JpaRepository<ProcessingProgress, Long> {

    List<ProcessingProgress> findByResourceIdOrderByStageOrder(Long resourceId);

    Optional<ProcessingProgress> findByResourceIdAndStage(Long resourceId, ProcessStage stage);

    @Modifying
    @Transactional
    void deleteByResourceId(Long resourceId);
}
