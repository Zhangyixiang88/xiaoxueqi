package com.eduresource.repository;

import com.eduresource.model.entity.ResourceReview;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ResourceReviewRepository extends JpaRepository<ResourceReview, Long>, JpaSpecificationExecutor<ResourceReview> {

    List<ResourceReview> findByResourceIdOrderByCreatedAtDesc(Long resourceId);
}
