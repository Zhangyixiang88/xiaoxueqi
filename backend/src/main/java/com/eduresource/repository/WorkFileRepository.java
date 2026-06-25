package com.eduresource.repository;

import com.eduresource.model.entity.WorkFile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface WorkFileRepository extends JpaRepository<WorkFile, Long>, JpaSpecificationExecutor<WorkFile> {

    List<WorkFile> findByWorkId(Long workId);

    List<WorkFile> findByWorkIdOrderBySortOrderAsc(Long workId);
}
