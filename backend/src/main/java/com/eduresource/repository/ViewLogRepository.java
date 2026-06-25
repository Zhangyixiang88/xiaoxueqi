package com.eduresource.repository;

import com.eduresource.model.entity.ViewLog;
import com.eduresource.model.enums.CommentTargetType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface ViewLogRepository extends JpaRepository<ViewLog, Long>, JpaSpecificationExecutor<ViewLog> {

    Optional<ViewLog> findByUserIdAndTargetTypeAndTargetIdAndViewDate(
            Long userId, CommentTargetType targetType, Long targetId, LocalDate viewDate);

    Optional<ViewLog> findByIpAddressAndTargetTypeAndTargetIdAndViewDate(
            String ipAddress, CommentTargetType targetType, Long targetId, LocalDate viewDate);

    @Query("SELECT COUNT(v) FROM ViewLog v WHERE v.targetType = :targetType AND v.targetId = :targetId")
    long countByTarget(@Param("targetType") CommentTargetType targetType, @Param("targetId") Long targetId);

    @Query("SELECT v.targetId, COUNT(v) as cnt FROM ViewLog v WHERE v.targetType = :targetType GROUP BY v.targetId ORDER BY cnt DESC")
    List<Object[]> findTopViewed(@Param("targetType") CommentTargetType targetType, Pageable pageable);
}
