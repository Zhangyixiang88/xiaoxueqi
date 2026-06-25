package com.eduresource.service;

import com.eduresource.model.dto.PageResponse;
import com.eduresource.model.entity.PreviewLog;
import com.eduresource.model.enums.PreviewMode;
import com.eduresource.model.enums.PreviewResult;
import com.eduresource.repository.PreviewLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class PreviewLogService {

    private final PreviewLogRepository previewLogRepository;

    @Transactional
    public void logPreview(Long userId, String targetType, Long targetId,
                           PreviewMode mode, PreviewResult result, String errorMessage) {
        PreviewLog previewLog = PreviewLog.builder()
                .userId(userId)
                .targetType(targetType)
                .targetId(targetId)
                .previewMode(mode)
                .result(result)
                .errorMessage(errorMessage)
                .build();

        previewLogRepository.save(previewLog);
        log.info("Preview log created: userId={}, targetType={}, targetId={}, mode={}, result={}",
                userId, targetType, targetId, mode, result);
    }

    public PageResponse<PreviewLog> getPreviewLogs(Long userId, int page, int size) {
        Page<PreviewLog> logPage = previewLogRepository.findByUserIdOrderByCreatedAtDesc(
                userId, PageRequest.of(page, size));

        return PageResponse.<PreviewLog>builder()
                .content(logPage.getContent())
                .totalElements(logPage.getTotalElements())
                .totalPages(logPage.getTotalPages())
                .number(page)
                .size(size)
                .build();
    }

    public PageResponse<PreviewLog> getPreviewLogsByTarget(String targetType, Long targetId, int page, int size) {
        Page<PreviewLog> logPage = previewLogRepository.findByTargetTypeAndTargetId(
                targetType, targetId,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));

        return PageResponse.<PreviewLog>builder()
                .content(logPage.getContent())
                .totalElements(logPage.getTotalElements())
                .totalPages(logPage.getTotalPages())
                .number(page)
                .size(size)
                .build();
    }
}
