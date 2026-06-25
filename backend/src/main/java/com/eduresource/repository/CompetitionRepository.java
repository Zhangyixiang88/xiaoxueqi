package com.eduresource.repository;

import com.eduresource.model.entity.Competition;
import com.eduresource.model.enums.CompetitionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface CompetitionRepository extends JpaRepository<Competition, Long>, JpaSpecificationExecutor<Competition> {

    Page<Competition> findByStatus(CompetitionStatus status, Pageable pageable);

    Page<Competition> findByStatusNot(CompetitionStatus status, Pageable pageable);

    Page<Competition> findByCreatedBy(Long createdBy, Pageable pageable);
}
