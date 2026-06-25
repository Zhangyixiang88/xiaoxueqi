package com.eduresource.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;

/**
 * DeepSeek content summary service.
 * Uses DeepSeek API to generate structured summaries from video transcripts.
 */
@Slf4j
@Service
public class DeepSeekSummaryService {

    @Value("${external.deepseek.api-key:}")
    private String apiKey;

    @Value("${external.deepseek.base-url:https://api.deepseek.com/v1}")
    private String baseUrl;

    private final RestTemplate restTemplate;

    public DeepSeekSummaryService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    private static final String SYSTEM_PROMPT =
        "You are a professional educational content summarization assistant. " +
        "Please generate a structured content summary based on the transcript of the teaching video.\n\n" +
        "Requirements:\n" +
        "1. Output in Chinese\n" +
        "2. Include the following sections:\n" +
        "   - [Core Topic]: Summarize the core topic in 1-2 sentences\n" +
        "   - [Key Points]: List 3-5 key knowledge points, each explained in one sentence\n" +
        "   - [Content Summary]: Summarize the main content in 3-5 paragraphs\n" +
        "   - [Target Audience]: Explain who this video is suitable for\n" +
        "3. Keep total output to 300-500 words\n" +
        "4. Be objective and accurate, based on the original content";

    /**
     * Summarize transcript text using DeepSeek API.
     */
    public String summarize(String transcriptText, String title) {
        log.info("Starting DeepSeek summary for resource: {}", title);

        if (apiKey == null || apiKey.isBlank()) {
            log.warn("DeepSeek API key not configured, returning simulated summary");
            return createSimulatedSummary(title);
        }

        if (transcriptText == null || transcriptText.isBlank()) {
            log.warn("Empty transcript text, cannot summarize");
            return "(Empty transcript, unable to generate summary)";
        }

        String inputText = transcriptText;
        if (inputText.length() > 30000) {
            inputText = inputText.substring(0, 30000) + "...(truncated)";
        }

        try {
            String url = baseUrl + "/chat/completions";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Bearer " + apiKey);

            List<Map<String, String>> messages = new ArrayList<>();

            Map<String, String> systemMsg = new LinkedHashMap<>();
            systemMsg.put("role", "system");
            systemMsg.put("content", SYSTEM_PROMPT);
            messages.add(systemMsg);

            Map<String, String> userMsg = new LinkedHashMap<>();
            userMsg.put("role", "user");
            userMsg.put("content", "Video Title: [" + title + "]\n\nVideo Transcript:\n" + inputText);
            messages.add(userMsg);

            Map<String, Object> body = new LinkedHashMap<>();
            body.put("model", "deepseek-chat");
            body.put("messages", messages);
            body.put("temperature", 0.3);
            body.put("max_tokens", 2000);

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);

            ResponseEntity<JsonNode> response = restTemplate.exchange(
                    url, HttpMethod.POST, request, JsonNode.class);

            JsonNode responseBody = response.getBody();
            if (responseBody == null) {
                throw new RuntimeException("Empty response from DeepSeek API");
            }

            JsonNode choices = responseBody.get("choices");
            if (choices == null || !choices.isArray() || choices.size() == 0) {
                throw new RuntimeException("No choices in DeepSeek response: " + responseBody);
            }

            String content = choices.get(0).get("message").get("content").asText();
            log.info("DeepSeek summary generated successfully, length: {}", content.length());

            return content;

        } catch (Exception e) {
            log.error("DeepSeek summary failed: {}", e.getMessage(), e);
            return createSimulatedSummary(title);
        }
    }

    /**
     * Fallback simulated summary when API is unavailable.
     */
    private String createSimulatedSummary(String title) {
        return "[Core Topic]\n" +
                "This video focuses on [" + title + "], covering core concepts and practical methods in this field.\n\n" +
                "[Key Points]\n" +
                "1. Fundamental concepts: Introduces basic definitions and theoretical framework\n" +
                "2. Practical methods: Explains specific operational steps and methodology\n" +
                "3. Case analysis: Demonstrates practical value through typical examples\n" +
                "4. Important notes: Points out common issues and coping strategies\n\n" +
                "[Content Summary]\n" +
                "The video starts from basic concepts and systematically introduces the core knowledge system. " +
                "The teaching content is well-structured, progressing from theory to practice. " +
                "Through rich case demonstrations, learners can intuitively understand how abstract concepts " +
                "apply in real scenarios. The overall difficulty is moderate, suitable for learners with some background.\n\n" +
                "[Target Audience]\n" +
                "Suitable for students and teachers in education technology and self-learners interested in this field.\n\n" +
                "(Note: This is a simulated summary. After deployment, it will be generated by the DeepSeek model based on audio transcription.)";
    }
}
