package com.eduresource.repository;

import com.eduresource.model.entity.Work;
import com.eduresource.model.enums.ResourceStatus;
import com.eduresource.model.enums.WorkType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface WorkRepository extends JpaRepository<Work, Long>, JpaSpecificationExecutor<Work> {

    Page<Work> findByUploaderId(Long uploaderId, Pageable pageable);

    Page<Work> findByStatus(ResourceStatus status, Pageable pageable);

    Page<Work> findByWorkType(WorkType workType, Pageable pageable);

    Page<Work> findByCategoryId(Long categoryId, Pageable pageable);

    @Query("SELECT w FROM Work w WHERE w.status = 'PUBLISHED' ORDER BY w.viewCount DESC")
    List<Work> findTopByViewCount(Pageable pageable);

    @Query("SELECT w FROM Work w WHERE w.status = 'PUBLISHED' ORDER BY w.publishedAt DESC")
    List<Work> findLatestPublished(Pageable pageable);

    List<Work> findByStatusAndDeletedAtBefore(ResourceStatus status, LocalDateTime dateTime);

    @Query("SELECT w FROM Work w WHERE w.status IN ('PENDING_REVIEW','UNDER_REVIEW') ORDER BY w.submittedAt ASC")
    Page<Work> findPendingReviewQueue(Pageable pageable);
}
