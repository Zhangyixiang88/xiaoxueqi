package com.eduresource.repository;

import com.eduresource.model.entity.SysCategory;
import com.eduresource.model.enums.MajorCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SysCategoryRepository extends JpaRepository<SysCategory, Long>, JpaSpecificationExecutor<SysCategory> {

    List<SysCategory> findByParentId(Long parentId);

    List<SysCategory> findByParentIdIsNull();

    List<SysCategory> findByMajorCategory(MajorCategory majorCategory);
}
