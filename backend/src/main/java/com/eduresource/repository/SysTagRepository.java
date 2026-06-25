package com.eduresource.repository;

import com.eduresource.model.entity.SysTag;
import com.eduresource.model.enums.MajorCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SysTagRepository extends JpaRepository<SysTag, Long>, JpaSpecificationExecutor<SysTag> {

    List<SysTag> findByMajorCategory(MajorCategory majorCategory);

    List<SysTag> findByIdIn(List<Long> ids);
}
