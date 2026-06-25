package com.eduresource.repository;

import com.eduresource.model.entity.Comment;
import com.eduresource.model.enums.CommentTargetType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CommentRepository extends JpaRepository<Comment, Long>, JpaSpecificationExecutor<Comment> {

    Page<Comment> findByTargetTypeAndTargetIdAndParentIdIsNull(
            CommentTargetType targetType, Long targetId, Pageable pageable);

    List<Comment> findByParentId(Long parentId);

    Page<Comment> findByParentIdOrderByCreatedAtAsc(Long parentId, Pageable pageable);

    @Query("SELECT COUNT(c) FROM Comment c WHERE c.targetType = :targetType AND c.targetId = :targetId AND c.isDeleted = false")
    long countByTarget(@Param("targetType") CommentTargetType targetType, @Param("targetId") Long targetId);

    List<Comment> findByTargetTypeAndTargetIdAndIsDeletedFalse(
            CommentTargetType targetType, Long targetId);
}
