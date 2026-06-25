package com.eduresource.repository;

import com.eduresource.model.entity.LikeRecord;
import com.eduresource.model.enums.CommentTargetType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LikeRecordRepository extends JpaRepository<LikeRecord, Long>, JpaSpecificationExecutor<LikeRecord> {

    Optional<LikeRecord> findByUserIdAndTargetTypeAndTargetId(
            Long userId, CommentTargetType targetType, Long targetId);

    @Query("SELECT COUNT(l) FROM LikeRecord l WHERE l.targetType = :targetType AND l.targetId = :targetId")
    long countByTarget(@Param("targetType") CommentTargetType targetType, @Param("targetId") Long targetId);

    boolean existsByUserIdAndTargetTypeAndTargetId(
            Long userId, CommentTargetType targetType, Long targetId);

    List<LikeRecord> findByUserIdAndTargetType(Long userId, CommentTargetType targetType);
}
