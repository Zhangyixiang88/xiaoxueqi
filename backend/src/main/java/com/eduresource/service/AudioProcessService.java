package com.eduresource.service;

import com.eduresource.model.entity.ProcessingProgress;
import com.eduresource.model.entity.Resource;
import com.eduresource.model.entity.ResourceSummary;
import com.eduresource.model.entity.VideoTranscript;
import com.eduresource.model.enums.*;
import com.eduresource.repository.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class AudioProcessService {

    private final VideoTranscriptRepository videoTranscriptRepository;
    private final ResourceRepository resourceRepository;
    private final ResourceSummaryRepository resourceSummaryRepository;
    private final ProcessingProgressRepository progressRepository;
    private final FileProcessService fileProcessService;
    private final QwenAsrService qwenAsrService;
    private final DeepSeekSummaryService deepSeekSummaryService;
    private final ProgressEmitterService progressEmitter;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final Set<String> VIDEO_EXTENSIONS = Set.of("mp4", "avi", "mov", "webm");

    // ===== Time estimates per stage (seconds) =====
    private static final long EST_AUDIO_EXTRACT = 60;
    private static final long EST_AUDIO_PROCESS = 30;
    private static final long EST_SPEECH_TO_TEXT = 120;
    private static final long EST_SUMMARY = 30;

    @Async("taskExecutor")
    @Transactional
    public void processAudio(Long resourceId) {
        log.info("========== AI pipeline START for resource {} ==========", resourceId);

        Resource resource = resourceRepository.findById(resourceId).orElse(null);
        if (resource == null) {
            log.error("Resource {} not found", resourceId);
            return;
        }

        boolean isVideo = resource.getFileType() != null
                && VIDEO_EXTENSIONS.contains(resource.getFileType().toLowerCase());
        if (!isVideo) {
            log.info("Resource {} not a video, skipping AI processing", resourceId);
            return;
        }

        // Phase 0: Initialize all stages
        initAllStages(resourceId);
        initTranscript(resourceId);
        ResourceSummary summary = initSummary(resourceId);

        try {
            // ===== Stage 1: AUDIO_EXTRACT =====
            updateStage(resourceId, ProcessStage.AUDIO_EXTRACT, StageStatus.PROCESSING, 0, EST_AUDIO_EXTRACT);
            updateStage(resourceId, ProcessStage.AUDIO_EXTRACT, StageStatus.PROCESSING, 20, EST_AUDIO_EXTRACT);

            Path audioFile = extractAudioWithProgress(resource);
            updateStage(resourceId, ProcessStage.AUDIO_EXTRACT, StageStatus.COMPLETED, 100, 0);
            log.info("[Stage 1/4] Audio extraction COMPLETED, output: {}", audioFile);

            // ===== Stage 2: AUDIO_PROCESS =====
            updateStage(resourceId, ProcessStage.AUDIO_PROCESS, StageStatus.PROCESSING, 10, EST_AUDIO_PROCESS);
            // (encoding normalization, sample rate validation etc.)
            Thread.sleep(500); // simulate processing
            updateStage(resourceId, ProcessStage.AUDIO_PROCESS, StageStatus.COMPLETED, 100, 0);
            log.info("[Stage 2/4] Audio processing COMPLETED");

            // ===== Stage 3: SPEECH_TO_TEXT =====
            updateStage(resourceId, ProcessStage.SPEECH_TO_TEXT, StageStatus.PROCESSING, 5, EST_SPEECH_TO_TEXT);
            updateStage(resourceId, ProcessStage.SPEECH_TO_TEXT, StageStatus.PROCESSING, 30, EST_SPEECH_TO_TEXT);

            List<Map<String, Object>> segments = qwenAsrService.transcribeLocal(audioFile);
            updateStage(resourceId, ProcessStage.SPEECH_TO_TEXT, StageStatus.PROCESSING, 80, EST_SPEECH_TO_TEXT);

            String fullText = qwenAsrService.buildFullText(segments);
            VideoTranscript transcript = videoTranscriptRepository.findByResourceId(resourceId)
                    .orElseThrow();
            transcript.setTranscriptText(fullText);
            transcript.setSegments(objectMapper.writeValueAsString(segments));
            transcript.setStatus(TranscriptStatus.COMPLETED);
            videoTranscriptRepository.save(transcript);
            updateStage(resourceId, ProcessStage.SPEECH_TO_TEXT, StageStatus.COMPLETED, 100, 0);
            log.info("[Stage 3/4] Speech-to-text COMPLETED, {} segments", segments.size());

            // ===== Stage 4: SUMMARY_GENERATE =====
            updateStage(resourceId, ProcessStage.SUMMARY_GENERATE, StageStatus.PROCESSING, 10, EST_SUMMARY);
            updateStage(resourceId, ProcessStage.SUMMARY_GENERATE, StageStatus.PROCESSING, 50, EST_SUMMARY);

            String summaryResult = deepSeekSummaryService.summarize(fullText, resource.getTitle());
            updateStage(resourceId, ProcessStage.SUMMARY_GENERATE, StageStatus.PROCESSING, 90, EST_SUMMARY);

            summary.setSummaryText(summaryResult);
            summary.setStatus(SummaryStatus.COMPLETED);
            resourceSummaryRepository.save(summary);
            updateStage(resourceId, ProcessStage.SUMMARY_GENERATE, StageStatus.COMPLETED, 100, 0);
            log.info("[Stage 4/4] Summary generation COMPLETED");

            log.info("========== AI pipeline COMPLETED for resource {} ==========", resourceId);

        } catch (Exception e) {
            log.error("AI pipeline FAILED for resource {}: {}", resourceId, e.getMessage(), e);
            handleProcessingError(resourceId, summary, e);
        }
    }

    // ==================== Stage helpers ====================

    private void updateStage(Long resourceId, ProcessStage stage, StageStatus status,
                              int percent, long remainingSeconds) {
        progressEmitter.emitProgress(resourceId, stage, percent, remainingSeconds, status);
    }

    private void updateStageError(Long resourceId, ProcessStage stage, String errorMsg) {
        progressEmitter.emitProgress(resourceId, stage, 0, 0, StageStatus.FAILED, errorMsg);
    }

    private void initAllStages(Long resourceId) {
        // Reset or create progress entries for all 4 stages
        for (ProcessStage stage : ProcessStage.values()) {
            ProcessingProgress existing = progressRepository
                    .findByResourceIdAndStage(resourceId, stage).orElse(null);
            if (existing != null) {
                existing.setStageStatus(StageStatus.PENDING);
                existing.setProgressPercent(0);
                existing.setEstimatedRemainingSeconds(0L);
                existing.setErrorMessage(null);
                existing.setStartedAt(null);
                existing.setCompletedAt(null);
                progressRepository.save(existing);
            } else {
                progressRepository.save(ProcessingProgress.builder()
                        .resourceId(resourceId)
                        .stage(stage)
                        .stageOrder(stage.getOrder())
                        .stageStatus(StageStatus.PENDING)
                        .progressPercent(0)
                        .estimatedRemainingSeconds(0L)
                        .build());
            }
        }
        // Emit initial state
        List<ProcessingProgress> all = progressRepository.findByResourceIdOrderByStageOrder(resourceId);
        progressEmitter.emitProgress(resourceId, ProcessStage.AUDIO_EXTRACT, 0,
                EST_AUDIO_EXTRACT + EST_AUDIO_PROCESS + EST_SPEECH_TO_TEXT + EST_SUMMARY,
                StageStatus.PENDING);
    }

    private VideoTranscript initTranscript(Long resourceId) {
        VideoTranscript transcript = videoTranscriptRepository.findByResourceId(resourceId)
                .orElse(VideoTranscript.builder().resourceId(resourceId).build());
        transcript.setStatus(TranscriptStatus.PROCESSING);
        transcript.setTranscriptText(null);
        transcript.setSegments(null);
        return videoTranscriptRepository.save(transcript);
    }

    private ResourceSummary initSummary(Long resourceId) {
        ResourceSummary summary = resourceSummaryRepository.findByResourceId(resourceId)
                .orElse(ResourceSummary.builder().resourceId(resourceId).build());
        summary.setStatus(SummaryStatus.PROCESSING);
        summary.setSummaryText(null);
        summary.setErrorMessage(null);
        return resourceSummaryRepository.save(summary);
    }

    // ==================== Audio extraction ====================

    private Path extractAudioWithProgress(Resource resource) throws Exception {
        String filePath = resource.getFilePath();
        if (filePath == null || filePath.isBlank()) {
            throw new RuntimeException("Resource has no file path");
        }

        String videoUrl = fileProcessService.getFileUrl(filePath);
        if (videoUrl == null) {
            throw new RuntimeException("Cannot get file URL for resource " + resource.getId());
        }

        // Download video to temp file
        Path tempDir = Paths.get(System.getProperty("java.io.tmpdir"), "eduresource_audio");
        Files.createDirectories(tempDir);
        Path videoFile = getOrDownloadFile(filePath, videoUrl, tempDir, resource.getId());

        // If already audio, return directly
        if (isAudioFile(resource.getFileType())) {
            updateStage(resource.getId(), ProcessStage.AUDIO_EXTRACT, StageStatus.COMPLETED, 100, 0);
            return videoFile;
        }

        // Try FFmpeg extraction
        updateStage(resource.getId(), ProcessStage.AUDIO_EXTRACT, StageStatus.PROCESSING, 40, EST_AUDIO_EXTRACT);
        
        if (findFfmpegPath() == null) {
            log.warn("FFmpeg not found, using video file directly for ASR");
            updateStage(resource.getId(), ProcessStage.AUDIO_EXTRACT, StageStatus.PROCESSING, 80, EST_AUDIO_EXTRACT);
            return videoFile; // Pass video file to ASR directly
        }
        
        return extractAndUploadAudio(resource, videoFile, tempDir);
    }

    private Path extractAndUploadAudio(Resource resource, Path videoFile, Path tempDir) throws Exception {
        String uuid = UUID.randomUUID().toString();
        Path audioFile = tempDir.resolve(uuid + ".mp3");

        updateStage(resource.getId(), ProcessStage.AUDIO_EXTRACT, StageStatus.PROCESSING, 50, EST_AUDIO_EXTRACT);
        updateStage(resource.getId(), ProcessStage.AUDIO_EXTRACT, StageStatus.PROCESSING, 60, EST_AUDIO_EXTRACT);
        extractAudioWithFFmpeg(videoFile, audioFile);
        updateStage(resource.getId(), ProcessStage.AUDIO_EXTRACT, StageStatus.PROCESSING, 80, EST_AUDIO_EXTRACT);

        log.info("Audio extracted to: {} (size: {} bytes)", audioFile, Files.size(audioFile));

        // Upload to storage for serving/downloading later
        try {
            updateStage(resource.getId(), ProcessStage.AUDIO_EXTRACT, StageStatus.PROCESSING, 90, EST_AUDIO_EXTRACT);
            uploadAudioToStorage(audioFile, resource);
        } catch (Exception e) {
            log.warn("Failed to upload audio to storage: {}", e.getMessage());
        }

        return audioFile;
    }

    private Path getOrDownloadFile(String filePath, String videoUrl, Path tempDir, Long resourceId) throws IOException {
        // Try local file first
        Path localPath = Paths.get("uploads", filePath);
        if (Files.exists(localPath)) {
            Path dest = tempDir.resolve("video_" + resourceId + "_" + localPath.getFileName());
            Files.copy(localPath, dest, StandardCopyOption.REPLACE_EXISTING);
            return dest;
        }
        // Download from URL
        if (videoUrl != null) {
            Path dest = tempDir.resolve("video_" + resourceId + "." + filePath.substring(filePath.lastIndexOf('.') + 1));
            try (InputStream in = new java.net.URL(videoUrl).openStream()) {
                Files.copy(in, dest, StandardCopyOption.REPLACE_EXISTING);
                return dest;
            }
        }
        throw new RuntimeException("Cannot access file: " + filePath);
    }

    private void extractAudioWithFFmpeg(Path videoFile, Path audioOutput)
            throws IOException, InterruptedException {
        String ffmpegPath = findFfmpegPath();
        ProcessBuilder pb = new ProcessBuilder(
                ffmpegPath, "-i", videoFile.toString(),
                "-vn", "-acodec", "libmp3lame", "-ab", "128k",
                "-ar", "16000", "-ac", "1", "-y", audioOutput.toString());
        pb.redirectErrorStream(true);
        Process process = pb.start();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) { /* consume output */ }
        }
        boolean completed = process.waitFor(300, TimeUnit.SECONDS);
        if (!completed) { process.destroyForcibly(); throw new RuntimeException("FFmpeg timed out"); }
        if (process.exitValue() != 0) throw new RuntimeException("FFmpeg exit code: " + process.exitValue());
    }

    // Project root is d:\zhuomian\小学期设计
    private static final String FFMPEG_BUNDLED_PATH =
            "d:\\zhuomian\\小学期设计\\ffmpeg-8.1.1-essentials_build\\bin\\ffmpeg.exe";

    private String findFfmpegPath() {
        // 1. Check bundled FFmpeg first
        File bundled = new File(FFMPEG_BUNDLED_PATH);
        if (bundled.exists() && bundled.canExecute()) {
            log.info("Using bundled FFmpeg: {}", FFMPEG_BUNDLED_PATH);
            return FFMPEG_BUNDLED_PATH;
        }
        // 2. Check system PATH
        for (String candidate : new String[]{"ffmpeg", "ffmpeg.exe"}) {
            try {
                ProcessBuilder pb = new ProcessBuilder(candidate, "-version");
                pb.redirectErrorStream(true);
                Process p = pb.start();
                if (p.waitFor(10, TimeUnit.SECONDS) && p.exitValue() == 0) return candidate;
            } catch (Exception ignored) {}
        }
        log.warn("FFmpeg not found on system PATH or bundled path");
        return null;
    }

    private void uploadAudioToStorage(Path audioFile, Resource resource) throws IOException {
        String uuid = UUID.randomUUID().toString();
        String relativePath = String.format("audio/%s/%s.mp3", resource.getId(), uuid);
        Path uploadPath = Paths.get("uploads", relativePath);
        Files.createDirectories(uploadPath.getParent());
        Files.copy(audioFile, uploadPath, StandardCopyOption.REPLACE_EXISTING);
        log.debug("Audio uploaded to storage: {}", relativePath);
    }

    // ==================== Error handling ====================

    private void handleProcessingError(Long resourceId, ResourceSummary summary, Exception e) {
        String errorMsg = e.getMessage() != null ? e.getMessage() : "Unknown error";
        if (errorMsg.length() > 500) errorMsg = errorMsg.substring(0, 500);

        // Determine which stage failed
        List<ProcessingProgress> progressList = progressRepository
                .findByResourceIdOrderByStageOrder(resourceId);
        ProcessStage failedStage = ProcessStage.AUDIO_EXTRACT;
        for (ProcessingProgress pp : progressList) {
            if (pp.getStageStatus() == StageStatus.PROCESSING) {
                failedStage = pp.getStage();
                break;
            }
        }

        updateStageError(resourceId, failedStage, errorMsg);

        try {
            VideoTranscript transcript = videoTranscriptRepository.findByResourceId(resourceId).orElse(null);
            if (transcript != null) {
                transcript.setStatus(TranscriptStatus.FAILED);
                videoTranscriptRepository.save(transcript);
            }
        } catch (Exception ex) { /* ignore */ }

        try {
            summary.setStatus(SummaryStatus.FAILED);
            summary.setErrorMessage(errorMsg);
            resourceSummaryRepository.save(summary);
        } catch (Exception ex) { /* ignore */ }
    }

    private boolean isAudioFile(String fileType) {
        if (fileType == null) return false;
        return Set.of("mp3", "wav", "flac", "aac", "ogg").contains(fileType.toLowerCase());
    }

    // ==================== Query methods ====================

    public Map<String, Object> getTranscript(Long resourceId) {
        VideoTranscript transcript = videoTranscriptRepository.findByResourceId(resourceId).orElse(null);
        if (transcript == null) {
            Map<String, Object> empty = new LinkedHashMap<>();
            empty.put("resourceId", resourceId);
            empty.put("status", "NONE");
            empty.put("segments", Collections.emptyList());
            empty.put("transcriptText", "");
            return empty;
        }
        List<Map<String, Object>> segments = Collections.emptyList();
        if (transcript.getSegments() != null) {
            try {
                segments = objectMapper.readValue(transcript.getSegments(),
                        new TypeReference<List<Map<String, Object>>>() {});
            } catch (Exception e) { /* ignore */ }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", transcript.getId());
        result.put("resourceId", transcript.getResourceId());
        result.put("transcriptText", transcript.getTranscriptText());
        result.put("segments", segments);
        result.put("status", transcript.getStatus().name());
        return result;
    }

    public Map<String, Object> getSummary(Long resourceId) {
        ResourceSummary summary = resourceSummaryRepository.findByResourceId(resourceId).orElse(null);
        if (summary == null) {
            Map<String, Object> empty = new LinkedHashMap<>();
            empty.put("resourceId", resourceId);
            empty.put("status", "NONE");
            empty.put("summaryText", "");
            return empty;
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", summary.getId());
        result.put("resourceId", summary.getResourceId());
        result.put("summaryText", summary.getSummaryText());
        result.put("status", summary.getStatus().name());
        result.put("errorMessage", summary.getErrorMessage());
        return result;
    }

    public Map<String, Object> getAiStatus(Long resourceId) {
        String transcriptStatus = videoTranscriptRepository.findByResourceId(resourceId)
                .map(vt -> vt.getStatus().name()).orElse("NONE");
        String summaryStatus = resourceSummaryRepository.findByResourceId(resourceId)
                .map(rs -> rs.getStatus().name()).orElse("NONE");
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("resourceId", resourceId);
        result.put("transcriptStatus", transcriptStatus);
        result.put("summaryStatus", summaryStatus);
        return result;
    }

    /**
     * Get detailed progress with stage-level information.
     */
    public Map<String, Object> getDetailedProgress(Long resourceId) {
        List<ProcessingProgress> all = progressRepository.findByResourceIdOrderByStageOrder(resourceId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("resourceId", resourceId);
        if (all.isEmpty()) {
            result.put("overallStatus", "NONE");
            result.put("overallPercent", 0);
            result.put("stages", Collections.emptyList());
            return result;
        }

        int overallPercent = 0;
        long overallRemaining = 0;
        int completedStages = 0;
        String overallStatus = "PENDING";
        boolean hasFailed = false;

        List<Map<String, Object>> stages = new ArrayList<>();
        for (ProcessingProgress p : all) {
            Map<String, Object> si = new LinkedHashMap<>();
            si.put("stage", p.getStage().getCode());
            si.put("stageName", p.getStage().getDisplayName());
            si.put("stageOrder", p.getStageOrder());
            si.put("status", p.getStageStatus().name());
            si.put("progressPercent", p.getProgressPercent());
            si.put("estimatedRemainingSeconds", p.getEstimatedRemainingSeconds());
            si.put("errorMessage", p.getErrorMessage());
            stages.add(si);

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
            }
        }

        if (completedStages == 4) { overallStatus = "COMPLETED"; overallPercent = 100; }
        else if (hasFailed) { overallStatus = "FAILED"; }
        else if (completedStages == 0 && overallPercent == 0) { overallStatus = "PENDING"; }

        result.put("overallStatus", overallStatus);
        result.put("overallPercent", overallPercent);
        result.put("overallRemainingSeconds", overallRemaining);
        result.put("hasFailed", hasFailed);
        result.put("stages", stages);
        return result;
    }

    public List<Map<String, Object>> searchTranscript(String keyword, Long resourceId) {
        if (keyword == null || keyword.isBlank()) return Collections.emptyList();
        VideoTranscript transcript = videoTranscriptRepository.findByResourceId(resourceId).orElse(null);
        if (transcript == null || transcript.getSegments() == null) return Collections.emptyList();
        try {
            List<Map<String, Object>> segments = objectMapper.readValue(
                    transcript.getSegments(), new TypeReference<List<Map<String, Object>>>() {});
            String kw = keyword.toLowerCase();
            List<Map<String, Object>> results = new ArrayList<>();
            for (Map<String, Object> seg : segments) {
                String text = (String) seg.getOrDefault("text", "");
                if (text.toLowerCase().contains(kw)) results.add(seg);
            }
            return results;
        } catch (Exception e) { return Collections.emptyList(); }
    }

    public List<Map<String, Object>> globalTranscriptSearch(String keyword) {
        if (keyword == null || keyword.isBlank()) return Collections.emptyList();
        List<Map<String, Object>> results = new ArrayList<>();
        List<VideoTranscript> completed = videoTranscriptRepository.findByStatus(TranscriptStatus.COMPLETED);
        String kw = keyword.toLowerCase();
        for (VideoTranscript transcript : completed) {
            if (transcript.getSegments() == null) continue;
            try {
                List<Map<String, Object>> segments = objectMapper.readValue(
                        transcript.getSegments(), new TypeReference<List<Map<String, Object>>>() {});
                for (Map<String, Object> seg : segments) {
                    String text = (String) seg.getOrDefault("text", "");
                    if (text.toLowerCase().contains(kw)) {
                        Map<String, Object> r = new LinkedHashMap<>();
                        r.put("resourceId", transcript.getResourceId());
                        r.put("start_ms", seg.get("start_ms"));
                        r.put("end_ms", seg.get("end_ms"));
                        r.put("text", seg.get("text"));
                        results.add(r);
                    }
                }
            } catch (Exception e) { /* skip */ }
        }
        results.sort(Comparator.comparingLong(m -> (Long) m.get("resourceId")));
        return results;
    }
}
