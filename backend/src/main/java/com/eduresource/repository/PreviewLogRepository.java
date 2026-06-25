package com.eduresource.repository;

import com.eduresource.model.entity.PreviewLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface PreviewLogRepository extends JpaRepository<PreviewLog, Long>, JpaSpecificationExecutor<PreviewLog> {

    Page<PreviewLog> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    Page<PreviewLog> findByTargetTypeAndTargetId(String targetType, Long targetId, Pageable pageable);
}
