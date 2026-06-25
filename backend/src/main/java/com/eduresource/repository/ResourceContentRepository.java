package com.eduresource.repository;

import com.eduresource.model.entity.ResourceContent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ResourceContentRepository extends JpaRepository<ResourceContent, Long>, JpaSpecificationExecutor<ResourceContent> {

    Optional<ResourceContent> findByResourceId(Long resourceId);
}
