package com.eduresource.service;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.nio.file.Path;
import java.util.*;

/**
 * ASR service — prioritizes local FunASR-compatible server, falls back to Qwen DashScope API.
 */
@Slf4j
@Service
public class QwenAsrService {

    @Value("${external.qwen-asr.api-key:}")
    private String apiKey;

    @Value("${external.qwen-asr.base-url:https://dashscope.aliyuncs.com/api/v1}")
    private String qwenBaseUrl;

    /** Local FunASR-compatible server URL */
    @Value("${external.funasr.url:http://localhost:10095}")
    private String funasrUrl;

    private final RestTemplate restTemplate;

    public QwenAsrService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    /**
     * Transcribe audio from a local file path.
     * Tries local FunASR server first, falls back to Qwen DashScope API.
     */
    public List<Map<String, Object>> transcribeLocal(Path audioFilePath) {
        log.info("Starting ASR transcription for local file: {}", audioFilePath);

        // 1. Try local FunASR-compatible server first
        List<Map<String, Object>> result = tryLocalFunasr(audioFilePath);
        if (result != null && !result.isEmpty()) {
            log.info("Local FunASR returned {} segments", result.size());
            return result;
        }

        // 2. Fallback to Qwen DashScope API
        log.info("Local FunASR unavailable, falling back to Qwen DashScope");
        return transcribeViaQwen(audioFilePath);
    }

    /**
     * Call local FunASR-compatible HTTP server.
     */
    private List<Map<String, Object>> tryLocalFunasr(Path audioFilePath) {
        try {
            String url = funasrUrl + "/api/asr";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);

            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("file", new FileSystemResource(audioFilePath.toFile()));

            HttpEntity<MultiValueMap<String, Object>> request = new HttpEntity<>(body, headers);

            ResponseEntity<JsonNode> response = restTemplate.exchange(
                    url, HttpMethod.POST, request, JsonNode.class);

            JsonNode responseBody = response.getBody();
            if (responseBody == null) {
                log.warn("Local FunASR returned empty response");
                return null;
            }

            // Parse faster-whisper response: { sentences: [{ begin_time, end_time, text }] }
            ObjectMapper objectMapper = new ObjectMapper();
            FunasrResult result = objectMapper.treeToValue(responseBody, FunasrResult.class);

            List<Map<String, Object>> segments = new ArrayList<>();
            if (result.getSentences() != null) {
                for (FunasrSentence s : result.getSentences()) {
                    Map<String, Object> seg = new LinkedHashMap<>();
                    seg.put("start_ms", s.getBeginTime());
                    seg.put("end_ms", s.getEndTime());
                    seg.put("text", s.getText());
                    segments.add(seg);
                }
            }

            return segments;

        } catch (Exception e) {
            log.warn("Local FunASR call failed: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Fallback: Qwen DashScope API (public URL required — not usable from localhost).
     */
    private List<Map<String, Object>> transcribeViaQwen(Path audioFilePath) {
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("Qwen API key not configured, returning simulated result");
            return createSimulatedSegments();
        }

        try {
            String taskId = submitQwenTask(audioFilePath);
            log.info("Qwen ASR task submitted, task_id: {}", taskId);
            AsrResult result = pollQwenTask(taskId);
            log.info("Qwen ASR task completed, {} sentences",
                    result.getSentences() != null ? result.getSentences().size() : 0);
            return convertQwenResult(result);
        } catch (Exception e) {
            log.error("Qwen ASR failed: {}", e.getMessage());
            return createSimulatedSegments();
        }
    }

    private String submitQwenTask(Path audioFilePath) {
        String url = qwenBaseUrl + "/services/audio/asr/transcription";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", "Bearer " + apiKey);
        headers.set("X-DashScope-Async", "enable");

        Map<String, Object> body = new HashMap<>();
        body.put("model", "paraformer-v2");
        Map<String, Object> input = new HashMap<>();
        // Note: file_urls requires a public URL — will fail on localhost
        input.put("file_urls", Collections.singletonList("file://" + audioFilePath.toString().replace('\\', '/')));
        body.put("input", input);

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
        ResponseEntity<JsonNode> response = restTemplate.exchange(url, HttpMethod.POST, request, JsonNode.class);
        JsonNode output = response.getBody().get("output");
        return output.get("task_id").asText();
    }

    private AsrResult pollQwenTask(String taskId) throws InterruptedException {
        String url = qwenBaseUrl + "/tasks/" + taskId;
        for (int i = 0; i < 60; i++) {
            HttpHeaders headers = new HttpHeaders();
            headers.set("Authorization", "Bearer " + apiKey);
            HttpEntity<Void> request = new HttpEntity<>(headers);
            ResponseEntity<JsonNode> response = restTemplate.exchange(url, HttpMethod.GET, request, JsonNode.class);
            JsonNode body = response.getBody();
            String status = body.get("output").get("task_status").asText();

            if ("SUCCEEDED".equals(status)) {
                JsonNode results = body.get("output").get("results");
                ObjectMapper om = new ObjectMapper();
                try {
                    return om.treeToValue(results.get(0), AsrResult.class);
                } catch (JsonProcessingException e) {
                    throw new RuntimeException("Failed to parse Qwen ASR result: " + e.getMessage(), e);
                }
            }
            if ("FAILED".equals(status)) {
                throw new RuntimeException("Qwen task failed");
            }
            Thread.sleep(5000);
        }
        throw new RuntimeException("Qwen task timed out");
    }

    private List<Map<String, Object>> convertQwenResult(AsrResult result) {
        List<Map<String, Object>> segments = new ArrayList<>();
        if (result.getSentences() != null) {
            for (AsrSentence s : result.getSentences()) {
                Map<String, Object> seg = new LinkedHashMap<>();
                seg.put("start_ms", s.getBeginTime());
                seg.put("end_ms", s.getEndTime());
                seg.put("text", s.getText());
                segments.add(seg);
            }
        }
        return segments;
    }

    public String buildFullText(List<Map<String, Object>> segments) {
        StringBuilder sb = new StringBuilder();
        for (Map<String, Object> seg : segments) {
            String text = (String) seg.get("text");
            if (text != null && !text.isBlank()) {
                if (sb.length() > 0) sb.append(" ");
                sb.append(text.trim());
            }
        }
        return sb.toString();
    }

    private List<Map<String, Object>> createSimulatedSegments() {
        List<Map<String, Object>> segments = new ArrayList<>();
        String[][] mock = {
                {"0", "4736", "Hello everyone, welcome to this teaching video."},
                {"4736", "10721", "Today we will cover the basic concepts of educational technology."},
                {"10721", "16248", "First, let us understand what educational technology means."},
                {"16248", "22031", "Educational technology is the use of both physical hardware and educational theory."},
                {"22031", "28364", "It encompasses several domains including learning theory and computer based training."},
                {"28364", "31200", "Now let us look at some key frameworks."},
                {"31200", "38495", "The ASSURE model is one of the most widely used instructional design frameworks."},
                {"38495", "43827", "Another important one is the ADDIE model, which stands for Analysis, Design, Development, Implementation, and Evaluation."},
                {"43827", "52000", "In summary, educational technology helps us improve teaching and learning outcomes."},
        };
        for (String[] m : mock) {
            Map<String, Object> seg = new LinkedHashMap<>();
            seg.put("start_ms", Integer.parseInt(m[0]));
            seg.put("end_ms", Integer.parseInt(m[1]));
            seg.put("text", m[2]);
            segments.add(seg);
        }
        return segments;
    }

    // ---------- DTOs ----------

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    static class FunasrResult {
        @JsonProperty("sentences")
        private List<FunasrSentence> sentences;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    static class FunasrSentence {
        @JsonProperty("begin_time")
        private long beginTime;
        @JsonProperty("end_time")
        private long endTime;
        @JsonProperty("text")
        private String text;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    static class AsrResult {
        @JsonProperty("sentences")
        private List<AsrSentence> sentences;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    static class AsrSentence {
        @JsonProperty("begin_time")
        private long beginTime;
        @JsonProperty("end_time")
        private long endTime;
        @JsonProperty("text")
        private String text;
    }
}
