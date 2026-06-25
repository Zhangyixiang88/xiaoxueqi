package com.eduresource.service;

import com.eduresource.model.entity.ProcessingProgress;
import com.eduresource.model.enums.ProcessStage;
import com.eduresource.model.enums.StageStatus;
import com.eduresource.repository.ProcessingProgressRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * SSE-based real-time progress emitter for AI processing.
 * Manages client connections and broadcasts progress updates.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProgressEmitterService {

    private final ProcessingProgressRepository progressRepository;

    // Map: resourceId -> list of active SSE emitters
    private final ConcurrentHashMap<Long, List<SseEmitter>> emitters = new ConcurrentHashMap<>();

    public SseEmitter subscribe(Long resourceId) {
        SseEmitter emitter = new SseEmitter(600_000L); // 10 min timeout

        emitters.computeIfAbsent(resourceId, k -> Collections.synchronizedList(new ArrayList<>()))
                .add(emitter);

        emitter.onCompletion(() -> removeEmitter(resourceId, emitter));
        emitter.onTimeout(() -> removeEmitter(resourceId, emitter));
        emitter.onError(e -> removeEmitter(resourceId, emitter));

        // Send current progress snapshot on connect
        sendCurrentProgress(resourceId, emitter);

        return emitter;
    }

    /**
     * Send current progress snapshot to a newly connected client.
     */
    private void sendCurrentProgress(Long resourceId, SseEmitter emitter) {
        try {
            List<ProcessingProgress> allProgress = progressRepository
                    .findByResourceIdOrderByStageOrder(resourceId);

            if (allProgress.isEmpty()) {
                // Initialize all 4 stages if none exist
                allProgress = initializeStages(resourceId);
            }

            Map<String, Object> snapshot = buildProgressSnapshot(resourceId, allProgress);
            emitter.send(SseEmitter.event()
                    .name("progress")
                    .data(snapshot));
        } catch (IOException e) {
            log.debug("Failed to send initial progress for resource {}: {}", resourceId, e.getMessage());
        }
    }

    /**
     * Push a progress update for a specific stage to all subscribers of a resource.
     */
    public void emitProgress(Long resourceId, ProcessStage stage, int percent,
                              long remainingSeconds, StageStatus status) {
        emitProgress(resourceId, stage, percent, remainingSeconds, status, null);
    }

    public void emitProgress(Long resourceId, ProcessStage stage, int percent,
                              long remainingSeconds, StageStatus status, String errorMessage) {
        // Persist progress
        ProcessingProgress progress = progressRepository
                .findByResourceIdAndStage(resourceId, stage)
                .orElse(ProcessingProgress.builder()
                        .resourceId(resourceId)
                        .stage(stage)
                        .stageOrder(stage.getOrder())
                        .build());

        progress.setProgressPercent(percent);
        progress.setEstimatedRemainingSeconds(remainingSeconds);
        progress.setStageStatus(status);

        if (StageStatus.PROCESSING == status && progress.getStartedAt() == null) {
            progress.setStartedAt(LocalDateTime.now());
        }
        if (StageStatus.COMPLETED == status || StageStatus.FAILED == status) {
            progress.setCompletedAt(LocalDateTime.now());
            progress.setProgressPercent(StageStatus.COMPLETED == status ? 100 : percent);
        }
        if (errorMessage != null) {
            progress.setErrorMessage(errorMessage);
        }

        progressRepository.save(progress);

        // Build snapshot and broadcast
        List<ProcessingProgress> allProgress = progressRepository
                .findByResourceIdOrderByStageOrder(resourceId);
        if (allProgress.isEmpty()) {
            allProgress = Collections.singletonList(progress);
        }

        Map<String, Object> snapshot = buildProgressSnapshot(resourceId, allProgress);
        broadcast(resourceId, snapshot);
    }

    /**
     * Broadcast a progress snapshot to all subscribers of a resource.
     */
    private void broadcast(Long resourceId, Map<String, Object> snapshot) {
        List<SseEmitter> resourceEmitters = emitters.get(resourceId);
        if (resourceEmitters == null || resourceEmitters.isEmpty()) return;

        List<SseEmitter> deadEmitters = new ArrayList<>();
        for (SseEmitter emitter : resourceEmitters) {
            try {
                emitter.send(SseEmitter.event()
                        .name("progress")
                        .data(snapshot));
            } catch (IOException e) {
                deadEmitters.add(emitter);
            }
        }
        resourceEmitters.removeAll(deadEmitters);
    }

    /**
     * Build a complete progress snapshot with overall progress.
     */
    private Map<String, Object> buildProgressSnapshot(Long resourceId,
                                                       List<ProcessingProgress> allProgress) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("resourceId", resourceId);
        snapshot.put("timestamp", System.currentTimeMillis());

        // Calculate overall progress (each stage = 25%)
        int overallPercent = 0;
        long overallRemaining = 0;
        int completedStages = 0;
        String overallStatus = "PENDING";
        boolean hasFailed = false;
        String failedStage = null;
        String failedError = null;

        List<Map<String, Object>> stages = new ArrayList<>();
        for (ProcessingProgress p : allProgress) {
            Map<String, Object> stageInfo = new LinkedHashMap<>();
            stageInfo.put("stage", p.getStage().getCode());
            stageInfo.put("stageName", p.getStage().getDisplayName());
            stageInfo.put("stageOrder", p.getStageOrder());
            stageInfo.put("status", p.getStageStatus().name());
            stageInfo.put("progressPercent", p.getProgressPercent());
            stageInfo.put("estimatedRemainingSeconds", p.getEstimatedRemainingSeconds());
            stageInfo.put("errorMessage", p.getErrorMessage());
            stages.add(stageInfo);

            // Calculate overall
            if (p.getStageStatus() == StageStatus.COMPLETED) {
                overallPercent += 25;
                completedStages++;
            } else if (p.getStageStatus() == StageStatus.PROCESSING) {
                overallPercent += p.getProgressPercent() * 25 / 100;
                overallRemaining = p.getEstimatedRemainingSeconds();
                overallStatus = "PROCESSING";
            } else if (p.getStageStatus() == StageStatus.FAILED) {
                overallPercent += p.getProgressPercent() * 25 / 100;
                hasFailed = true;
                failedStage = p.getStage().getCode();
                failedError = p.getErrorMessage();
            }
        }

        if (completedStages == 4) {
            overallStatus = "COMPLETED";
            overallPercent = 100;
        } else if (hasFailed) {
            overallStatus = "FAILED";
        } else if (completedStages == 0 && overallPercent == 0) {
            overallStatus = "PENDING";
        }

        snapshot.put("overallPercent", overallPercent);
        snapshot.put("overallRemainingSeconds", overallRemaining);
        snapshot.put("overallStatus", overallStatus);
        snapshot.put("hasFailed", hasFailed);
        snapshot.put("failedStage", failedStage);
        snapshot.put("failedError", failedError);
        snapshot.put("stages", stages);

        return snapshot;
    }

    /**
     * Initialize all 4 stages for a resource (only creates if not exist).
     */
    private List<ProcessingProgress> initializeStages(Long resourceId) {
        List<ProcessingProgress> stages = new ArrayList<>();
        for (ProcessStage stage : ProcessStage.values()) {
            ProcessingProgress existing = progressRepository
                    .findByResourceIdAndStage(resourceId, stage).orElse(null);
            if (existing != null) {
                stages.add(existing);
            } else {
                ProcessingProgress p = ProcessingProgress.builder()
                        .resourceId(resourceId)
                        .stage(stage)
                        .stageOrder(stage.getOrder())
                        .stageStatus(StageStatus.PENDING)
                        .progressPercent(0)
                        .estimatedRemainingSeconds(0L)
                        .build();
                stages.add(progressRepository.save(p));
            }
        }
        return stages;
    }

    private void removeEmitter(Long resourceId, SseEmitter emitter) {
        List<SseEmitter> list = emitters.get(resourceId);
        if (list != null) {
            list.remove(emitter);
            if (list.isEmpty()) {
                emitters.remove(resourceId);
            }
        }
    }
}
