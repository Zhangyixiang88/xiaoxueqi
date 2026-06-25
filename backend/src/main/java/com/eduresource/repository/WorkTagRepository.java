package com.eduresource.repository;

import com.eduresource.model.entity.WorkTag;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
public interface WorkTagRepository extends JpaRepository<WorkTag, Long>, JpaSpecificationExecutor<WorkTag> {

    List<WorkTag> findByWorkId(Long workId);

    List<WorkTag> findByTagId(Long tagId);

    @Modifying
    @Transactional
    void deleteByWorkId(Long workId);

    List<WorkTag> findByWorkIdIn(List<Long> workIds);

    List<WorkTag> findByTagIdIn(List<Long> tagIds);
}
