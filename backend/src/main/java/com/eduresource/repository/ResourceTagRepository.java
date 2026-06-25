package com.eduresource.repository;

import com.eduresource.model.entity.ResourceTag;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
public interface ResourceTagRepository extends JpaRepository<ResourceTag, Long>, JpaSpecificationExecutor<ResourceTag> {

    List<ResourceTag> findByResourceId(Long resourceId);

    List<ResourceTag> findByTagId(Long tagId);

    @Modifying
    @Transactional
    void deleteByResourceId(Long resourceId);

    List<ResourceTag> findByResourceIdIn(List<Long> resourceIds);

    List<ResourceTag> findByTagIdIn(List<Long> tagIds);
}
