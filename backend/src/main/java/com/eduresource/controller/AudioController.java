package com.eduresource.controller;

import com.eduresource.model.dto.ApiResponse;
import com.eduresource.service.AudioProcessService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/audio")
@RequiredArgsConstructor
public class AudioController {

    private final AudioProcessService audioProcessService;

    @PostMapping("/process/{resourceId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> processAudio(@PathVariable Long resourceId) {
        audioProcessService.processAudio(resourceId);
        return ApiResponse.success("ASR task started", null);
    }

    @GetMapping("/transcript/{resourceId}")
    public ApiResponse<Map<String, Object>> getTranscript(@PathVariable Long resourceId) {
        Map<String, Object> transcript = audioProcessService.getTranscript(resourceId);
        return ApiResponse.success(transcript);
    }

    @GetMapping("/search")
    public ApiResponse<List<Map<String, Object>>> searchTranscripts(
            @RequestParam String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return ApiResponse.success(new ArrayList<>());
        }

        List<Map<String, Object>> results = audioProcessService.globalTranscriptSearch(keyword);
        // Convert to legacy format
        List<Map<String, Object>> legacyResults = new ArrayList<>();
        for (Map<String, Object> r : results) {
            Map<String, Object> hit = new HashMap<>();
            hit.put("resourceId", r.get("resourceId"));
            hit.put("startMs", r.get("start_ms"));
            hit.put("endMs", r.get("end_ms"));
            hit.put("text", r.get("text"));
            legacyResults.add(hit);
        }
        return ApiResponse.success(legacyResults);
    }

    @GetMapping("/status/{resourceId}")
    public ApiResponse<Map<String, Object>> getTranscriptStatus(@PathVariable Long resourceId) {
        Map<String, Object> status = audioProcessService.getAiStatus(resourceId);
        Map<String, Object> result = new HashMap<>();
        result.put("transcriptStatus", status.get("transcriptStatus"));
        result.put("summaryStatus", status.get("summaryStatus"));
        return ApiResponse.success(result);
    }
}
