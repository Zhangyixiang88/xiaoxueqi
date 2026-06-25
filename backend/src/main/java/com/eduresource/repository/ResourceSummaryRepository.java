package com.eduresource.repository;

import com.eduresource.model.entity.ResourceSummary;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ResourceSummaryRepository extends JpaRepository<ResourceSummary, Long> {

    Optional<ResourceSummary> findByResourceId(Long resourceId);
}
