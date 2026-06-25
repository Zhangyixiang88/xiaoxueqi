package com.eduresource.repository;

import com.eduresource.model.entity.PptDesign;
import com.eduresource.model.enums.PptDesignStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PptDesignRepository extends JpaRepository<PptDesign, Long>, JpaSpecificationExecutor<PptDesign> {

    Page<PptDesign> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    List<PptDesign> findByStatus(PptDesignStatus status);
}
