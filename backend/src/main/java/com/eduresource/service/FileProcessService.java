package com.eduresource.service;

import com.eduresource.exception.BusinessException;
import com.eduresource.exception.ErrorCode;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MinioClient;
import io.minio.RemoveObjectArgs;
import io.minio.UploadObjectArgs;
import io.minio.http.Method;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
public class FileProcessService {

    @Value("${file.upload-dir:uploads}")
    private String uploadDir;

    @Autowired(required = false)
    private MinioClient minioClient;

    @Value("${minio.bucket:eduresource}")
    private String minioBucket;

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            "mp4", "avi", "mov", "webm",
            "mp3", "wav", "flac", "aac", "ogg",
            "pdf", "doc", "docx", "ppt", "pptx", "xls", "xlsx", "txt", "csv",
            "jpg", "jpeg", "png", "gif", "webp", "svg",
            "zip", "rar", "7z"
    );

    private static final long MAX_FILE_SIZE = 500L * 1024 * 1024;

    private static final Set<String> IMAGE_EXTENSIONS = Set.of("jpg", "jpeg", "png", "gif", "webp", "svg");

    private static final Set<String> VIDEO_EXTENSIONS = Set.of("mp4", "avi", "mov", "webm");

    private static final Set<String> AUDIO_EXTENSIONS = Set.of("mp3", "wav", "flac", "aac", "ogg");

    public Map<String, Object> uploadFile(MultipartFile file, String module) {
        if (file == null || file.isEmpty()) {
            log.warn("Upload failed: file is null or empty");
            throw new BusinessException(ErrorCode.FILE_UPLOAD_FAILED, "文件为空，请选择有效的文件");
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            log.warn("Upload failed: file size {} exceeds limit", file.getSize());
            throw new BusinessException(ErrorCode.FILE_SIZE_EXCEEDED);
        }

        String originalFilename = file.getOriginalFilename();
        String extension = getExtension(originalFilename).toLowerCase();

        if (extension.isEmpty()) {
            log.warn("Upload failed: cannot determine file extension from filename: {}", originalFilename);
            throw new BusinessException(ErrorCode.FILE_TYPE_NOT_SUPPORTED, "无法识别文件类型，文件名缺少扩展名");
        }

        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            log.warn("Upload failed: unsupported file type .{} (original: {})", extension, originalFilename);
            throw new BusinessException(ErrorCode.FILE_TYPE_NOT_SUPPORTED,
                    "不支持的文件类型: ." + extension + "，支持的类型: " + String.join(", ", ALLOWED_EXTENSIONS));
        }

        LocalDate now = LocalDate.now();
        String uuid = UUID.randomUUID().toString();
        String relativePath = String.format("%s/%d/%02d/%s.%s",
                module, now.getYear(), now.getMonthValue(), uuid, extension);

        try {
            if (minioClient != null) {
                Path tempFile = Files.createTempFile("upload-", "." + extension);
                file.transferTo(tempFile.toFile());

                minioClient.uploadObject(
                        UploadObjectArgs.builder()
                                .bucket(minioBucket)
                                .object(relativePath)
                                .filename(tempFile.toString())
                                .contentType(file.getContentType())
                                .build()
                );

                Files.deleteIfExists(tempFile);

                log.info("File uploaded to MinIO: {}/{}", minioBucket, relativePath);
            } else {
                Path uploadPath = Paths.get(uploadDir).toAbsolutePath();
                Path targetPath = uploadPath.resolve(relativePath).normalize();

                // Validate target is within upload directory
                if (!targetPath.startsWith(uploadPath)) {
                    log.error("Upload path traversal attempt: {}", relativePath);
                    throw new BusinessException(ErrorCode.FILE_UPLOAD_FAILED, "非法的文件路径");
                }

                Files.createDirectories(targetPath.getParent());
                file.transferTo(targetPath.toFile());

                log.info("File saved to local: {} (size: {} bytes)", targetPath, file.getSize());
            }

            Map<String, Object> fileInfo = new HashMap<>();
            fileInfo.put("path", relativePath);
            fileInfo.put("size", file.getSize());
            fileInfo.put("type", extension);
            fileInfo.put("originalName", originalFilename);

            return fileInfo;
        } catch (BusinessException e) {
            throw e;
        } catch (IOException e) {
            log.error("File upload IO error: filename={}, size={}", originalFilename, file.getSize(), e);
            throw new BusinessException(ErrorCode.FILE_UPLOAD_FAILED, "文件写入失败: " + e.getMessage());
        } catch (Exception e) {
            log.error("File upload unexpected error: filename={}", originalFilename, e);
            throw new BusinessException(ErrorCode.FILE_UPLOAD_FAILED, "上传失败: " + e.getMessage());
        }
    }

    public String getFileUrl(String filePath) {
        if (filePath == null || filePath.isBlank()) {
            return null;
        }

        try {
            if (minioClient != null) {
                return minioClient.getPresignedObjectUrl(
                        GetPresignedObjectUrlArgs.builder()
                                .method(Method.GET)
                                .bucket(minioBucket)
                                .object(filePath)
                                .expiry(3600)
                                .build()
                );
            } else {
                return "/api/files/" + filePath;
            }
        } catch (Exception e) {
            log.error("Failed to get file URL for path: {}", filePath, e);
            return "/api/files/" + filePath;
        }
    }

    public void deleteFile(String filePath) {
        if (filePath == null || filePath.isBlank()) {
            return;
        }

        try {
            if (minioClient != null) {
                minioClient.removeObject(
                        RemoveObjectArgs.builder()
                                .bucket(minioBucket)
                                .object(filePath)
                                .build()
                );
                log.info("File deleted from MinIO: {}/{}", minioBucket, filePath);
            } else {
                Path targetPath = Paths.get(uploadDir, filePath);
                Files.deleteIfExists(targetPath);
                log.info("Local file deleted: {}", targetPath);
            }
        } catch (Exception e) {
            log.error("Failed to delete file: {}", filePath, e);
        }
    }

    public boolean isImageFile(String extension) {
        return extension != null && IMAGE_EXTENSIONS.contains(extension.toLowerCase());
    }

    public boolean isVideoFile(String extension) {
        return extension != null && VIDEO_EXTENSIONS.contains(extension.toLowerCase());
    }

    public boolean isAudioFile(String extension) {
        return extension != null && AUDIO_EXTENSIONS.contains(extension.toLowerCase());
    }

    private String getExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        return filename.substring(filename.lastIndexOf('.') + 1);
    }
}
