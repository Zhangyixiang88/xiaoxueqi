package com.eduresource.controller;

import jakarta.servlet.ServletContext;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.HandlerMapping;

import java.net.MalformedURLException;
import java.nio.file.Path;
import java.nio.file.Paths;

@Slf4j
@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class FileController {

    @Value("${file.upload-dir:uploads}")
    private String uploadDir;

    private final ServletContext servletContext;

    @GetMapping("/**")
    public ResponseEntity<Resource> serveFile(HttpServletRequest request) {
        // Extract the remaining path after /api/files/
        String restPath = (String) request.getAttribute(
                HandlerMapping.PATH_WITHIN_HANDLER_MAPPING_ATTRIBUTE);
        if (restPath == null) {
            return ResponseEntity.notFound().build();
        }
        String bestMatchPattern = (String) request.getAttribute(
                HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        // Remove the prefix matched by the handler pattern
        String fileName = restPath;
        if (bestMatchPattern != null && !bestMatchPattern.equals("/**")) {
            // Spring 5+ AntPathMatcher.extractPathWithinPattern equivalent
            fileName = new org.springframework.util.AntPathMatcher()
                    .extractPathWithinPattern(bestMatchPattern, restPath);
        }
        // Also strip leading /api/files/ if present
        if (fileName.startsWith("/")) {
            fileName = fileName.substring(1);
        }

        if (fileName.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        try {
            Path filePath = Paths.get(uploadDir).resolve(fileName).normalize();

            // Prevent path traversal
            if (!filePath.startsWith(Paths.get(uploadDir).normalize())) {
                log.warn("Path traversal attempt: {}", fileName);
                return ResponseEntity.badRequest().build();
            }

            Resource resource = new UrlResource(filePath.toUri());

            if (!resource.exists() || !resource.isReadable()) {
                return ResponseEntity.notFound().build();
            }

            String mimeType = servletContext.getMimeType(filePath.toString());
            if (mimeType == null) {
                mimeType = MediaType.APPLICATION_OCTET_STREAM_VALUE;
            }

            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(mimeType))
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "inline; filename=\"" + resource.getFilename() + "\"")
                    .body(resource);
        } catch (MalformedURLException e) {
            log.error("Failed to serve file: {}", fileName, e);
            return ResponseEntity.badRequest().build();
        }
    }
}
