package com.eduresource.repository;

import com.eduresource.model.entity.Resource;
import com.eduresource.model.enums.ResourceStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ResourceRepository extends JpaRepository<Resource, Long>, JpaSpecificationExecutor<Resource> {

    Page<Resource> findByUploaderId(Long uploaderId, Pageable pageable);

    Page<Resource> findByStatus(ResourceStatus status, Pageable pageable);

    Page<Resource> findByStatusAndUploaderId(ResourceStatus status, Long uploaderId, Pageable pageable);

    Page<Resource> findByCategoryId(Long categoryId, Pageable pageable);

    @Query("SELECT r FROM Resource r WHERE r.status = 'PUBLISHED' ORDER BY r.viewCount DESC")
    List<Resource> findTopByViewCount(Pageable pageable);

    @Query("SELECT r FROM Resource r WHERE r.status = 'PUBLISHED' ORDER BY r.publishedAt DESC")
    List<Resource> findLatestPublished(Pageable pageable);

    @Query("SELECT COUNT(r) FROM Resource r WHERE r.uploaderId = :userId AND r.status = 'PUBLISHED'")
    long countPublishedByUser(@Param("userId") Long userId);

    List<Resource> findByStatusAndDeletedAtBefore(ResourceStatus status, LocalDateTime dateTime);

    @Query("SELECT r FROM Resource r WHERE r.status IN ('PENDING_REVIEW','UNDER_REVIEW') ORDER BY r.submittedAt ASC")
    Page<Resource> findPendingReviewQueue(Pageable pageable);
}
