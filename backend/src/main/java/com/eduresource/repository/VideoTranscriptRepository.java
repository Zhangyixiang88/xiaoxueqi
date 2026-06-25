package com.eduresource.repository;

import com.eduresource.model.entity.VideoTranscript;
import com.eduresource.model.enums.TranscriptStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface VideoTranscriptRepository extends JpaRepository<VideoTranscript, Long>, JpaSpecificationExecutor<VideoTranscript> {

    Optional<VideoTranscript> findByResourceId(Long resourceId);

    List<VideoTranscript> findByStatus(TranscriptStatus status);
}
