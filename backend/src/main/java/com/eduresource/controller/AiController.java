package com.eduresource.controller;

import com.eduresource.model.dto.ApiResponse;
import com.eduresource.service.AudioProcessService;
import com.eduresource.service.ProgressEmitterService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;

/**
 * AI resource processing APIs.
 * Transcript query, AI summary, processing status, transcript search, real-time progress.
 */
@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AiController {

    private final AudioProcessService audioProcessService;
    private final ProgressEmitterService progressEmitterService;

    @GetMapping("/resources/{id}/transcript")
    public ApiResponse<Map<String, Object>> getTranscript(@PathVariable Long id) {
        Map<String, Object> transcript = audioProcessService.getTranscript(id);
        return ApiResponse.success(transcript);
    }

    @GetMapping("/resources/{id}/summary")
    public ApiResponse<Map<String, Object>> getSummary(@PathVariable Long id) {
        Map<String, Object> summary = audioProcessService.getSummary(id);
        return ApiResponse.success(summary);
    }

    @GetMapping("/resources/{id}/ai-status")
    public ApiResponse<Map<String, Object>> getAiStatus(@PathVariable Long id) {
        Map<String, Object> status = audioProcessService.getAiStatus(id);
        return ApiResponse.success(status);
    }

    /**
     * Get detailed progress with stage-level information (REST).
     */
    @GetMapping("/resources/{id}/ai-progress")
    public ApiResponse<Map<String, Object>> getDetailedProgress(@PathVariable Long id) {
        Map<String, Object> progress = audioProcessService.getDetailedProgress(id);
        return ApiResponse.success(progress);
    }

    /**
     * SSE endpoint for real-time progress streaming.
     * Client connects and receives progress events as the AI pipeline processes.
     */
    @GetMapping(value = "/resources/{id}/ai-progress-stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamProgress(@PathVariable Long id) {
        log.debug("SSE client connected for resource {}", id);
        return progressEmitterService.subscribe(id);
    }

    @GetMapping("/resources/{id}/transcript/search")
    public ApiResponse<List<Map<String, Object>>> searchTranscript(
            @PathVariable Long id,
            @RequestParam String keyword) {
        List<Map<String, Object>> results = audioProcessService.searchTranscript(keyword, id);
        return ApiResponse.success(results);
    }

    @GetMapping("/search/transcripts")
    public ApiResponse<List<Map<String, Object>>> globalTranscriptSearch(
            @RequestParam String keyword) {
        List<Map<String, Object>> results = audioProcessService.globalTranscriptSearch(keyword);
        return ApiResponse.success(results);
    }

    @GetMapping("/resources/{id}/ai-process")
    public ApiResponse<Map<String, Object>> triggerAiProcess(@PathVariable Long id) {
        log.info("Manual trigger AI processing for resource {}", id);
        audioProcessService.processAudio(id);
        Map<String, Object> status = audioProcessService.getAiStatus(id);
        return ApiResponse.success(status);
    }
}
