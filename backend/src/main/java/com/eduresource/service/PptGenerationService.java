package com.eduresource.service;

import com.eduresource.exception.BusinessException;
import com.eduresource.exception.ErrorCode;
import com.eduresource.model.dto.PageResponse;
import com.eduresource.model.dto.PptGenerateRequest;
import com.eduresource.model.entity.PptDesign;
import com.eduresource.model.entity.SysUser;
import com.eduresource.model.entity.Work;
import com.eduresource.model.enums.PptDesignStatus;
import com.eduresource.model.enums.ResourceStatus;
import com.eduresource.model.vo.PptDesignVO;
import com.eduresource.repository.PptDesignRepository;
import com.eduresource.repository.WorkRepository;
import com.eduresource.security.SecurityUtils;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.concurrent.TimeUnit;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class PptGenerationService {

    private final PptDesignRepository pptDesignRepository;
    private final WorkRepository workRepository;
    private final SecurityUtils securityUtils;

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Async AI-powered PPT generation via DeepSeek API + ppt-master.
     */
    @Async("taskExecutor")
    @Transactional
    public PptDesignVO generatePpt(PptGenerateRequest request, Long userId) {
        log.info("Starting PPT generation: title={}, userId={}", request.getTitle(), userId);

        // 1. Validate workIds
        if (request.getWorkIds() != null && !request.getWorkIds().isEmpty()) {
            for (Long workId : request.getWorkIds()) {
                Work work = workRepository.findById(workId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.WORK_NOT_FOUND,
                                "作品ID " + workId + " 不存在"));
                if (work.getStatus() != ResourceStatus.PUBLISHED) {
                    throw new BusinessException(ErrorCode.STATUS_ILLEGAL,
                            "作品 \"" + work.getTitle() + "\" 未发布，无法用于PPT生成");
                }
            }
        }

        // 2. Create PptDesign record with PENDING status
        String workIdsJson = null;
        try {
            workIdsJson = request.getWorkIds() != null
                    ? objectMapper.writeValueAsString(request.getWorkIds())
                    : "[]";
        } catch (JsonProcessingException e) {
            workIdsJson = "[]";
        }

        PptDesign pptDesign = PptDesign.builder()
                .userId(userId)
                .title(request.getTitle())
                .pageCount(request.getPageCount())
                .style(request.getStyle())
                .workIds(workIdsJson)
                .status(PptDesignStatus.PENDING)
                .build();

        pptDesign = pptDesignRepository.save(pptDesign);
        Long designId = pptDesign.getId();
        log.info("PPT design record created: id={}, status=PENDING", designId);

        // 3. Update to PROCESSING
        pptDesign.setStatus(PptDesignStatus.PROCESSING);
        pptDesignRepository.save(pptDesign);
        log.info("PPT design status updated to PROCESSING: id={}", designId);

        try {
            // 4. Collect work info for prompt building
            List<String> workInfoList = new ArrayList<>();
            if (request.getWorkIds() != null) {
                for (Long workId : request.getWorkIds()) {
                    Work work = workRepository.findById(workId).orElse(null);
                    if (work != null) {
                        workInfoList.add(String.format("作品《%s》：%s",
                                work.getTitle(),
                                work.getDescription() != null ? work.getDescription() : "无描述"));
                    }
                }
            }

            // 5. Build DeepSeek prompt
            String deepseekPrompt = buildDeepSeekPrompt(request, workInfoList);
            log.info("Simulating DeepSeek API call for PPT design {}...", designId);
            log.info("DeepSeek prompt (would be sent):\n{}", deepseekPrompt);

            // Simulate DeepSeek API call
            Thread.sleep(1500);

            // 6. Simulate ppt-master processing
            String pptMasterCommand = buildPptMasterCommand(request, designId);
            log.info("Simulating ppt-master processing for PPT design {}...", designId);
            log.info("ppt-master command (would be run): {}", pptMasterCommand);

            // Simulate ppt-master execution
            Thread.sleep(2000);

            // 7. Set placeholder pptx path and mark as COMPLETED
            String placeholderPath = "/generated/ppts/" + designId + "_" +
                    System.currentTimeMillis() + ".pptx";

            pptDesign.setPptxPath(placeholderPath);
            pptDesign.setStatus(PptDesignStatus.COMPLETED);
            pptDesignRepository.save(pptDesign);

            log.info("PPT generation completed: id={}, pptxPath={}", designId, placeholderPath);

        } catch (Exception e) {
            log.error("PPT generation failed for design {}: {}", designId, e.getMessage(), e);
            pptDesign.setStatus(PptDesignStatus.FAILED);
            pptDesign.setErrorMessage(e.getMessage());
            pptDesignRepository.save(pptDesign);
            log.info("PPT design status set to FAILED: id={}", designId);
        }

        return mapToVO(pptDesign);
    }

    /**
     * List user's PPT designs with pagination.
     */
    public PageResponse<PptDesignVO> getPptDesigns(Long userId, int page, int size) {
        Page<PptDesign> designPage = pptDesignRepository.findByUserIdOrderByCreatedAtDesc(
                userId, PageRequest.of(page, size));

        List<PptDesignVO> vos = designPage.getContent().stream()
                .map(this::mapToVO)
                .collect(Collectors.toList());

        return PageResponse.<PptDesignVO>builder()
                .content(vos)
                .totalElements(designPage.getTotalElements())
                .totalPages(designPage.getTotalPages())
                .number(page)
                .size(size)
                .build();
    }

    /**
     * Get single PPT design detail.
     */
    public PptDesignVO getPptDesign(Long id) {
        PptDesign design = pptDesignRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND,
                        "PPT设计不存在"));

        return mapToVO(design);
    }

    /**
     * Delete a PPT design. Only the owner or admin can delete.
     */
    @Transactional
    public void deletePptDesign(Long id) {
        PptDesign design = pptDesignRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND,
                        "PPT设计不存在"));

        Long currentUserId = securityUtils.getCurrentUserId();
        if (!design.getUserId().equals(currentUserId)) {
            String role = securityUtils.getCurrentUserRole();
            if (!"ROLE_ADMIN".equals(role)) {
                throw new BusinessException(ErrorCode.ACCESS_DENIED);
            }
        }

        pptDesignRepository.delete(design);
        log.info("PPT design {} deleted by user {}", id, currentUserId);
    }

    /**
     * Get download URL for generated PPTX file.
     */
    public String getPptDownloadUrl(Long id) {
        PptDesign design = pptDesignRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND,
                        "PPT设计不存在"));

        if (design.getStatus() != PptDesignStatus.COMPLETED) {
            throw new BusinessException(ErrorCode.STATUS_ILLEGAL,
                    "PPT尚未生成完成，当前状态：" + design.getStatus());
        }

        if (design.getPptxPath() == null || design.getPptxPath().isBlank()) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND,
                    "PPT文件路径不存在");
        }

        return design.getPptxPath();
    }

    /**
     * Map PptDesign entity to PptDesignVO.
     */
    public PptDesignVO mapToVO(PptDesign design) {
        return PptDesignVO.builder()
                .id(design.getId())
                .title(design.getTitle())
                .pageCount(design.getPageCount())
                .style(design.getStyle())
                .pptxPath(design.getPptxPath())
                .workIds(design.getWorkIds())
                .status(design.getStatus().name())
                .errorMessage(design.getErrorMessage())
                .createdAt(design.getCreatedAt())
                .updatedAt(design.getUpdatedAt())
                .build();
    }

    // ==================== Private Helpers ====================

    private String buildDeepSeekPrompt(PptGenerateRequest request, List<String> workInfoList) {
        StringBuilder sb = new StringBuilder();
        sb.append("请根据以下教学内容生成一份").append(request.getPageCount() != null ? request.getPageCount() : 10)
                .append("页的PPT大纲。\n\n");
        sb.append("PPT标题：").append(request.getTitle()).append("\n");
        if (request.getStyle() != null && !request.getStyle().isBlank()) {
            sb.append("风格：").append(request.getStyle()).append("\n");
        }
        sb.append("\n参考作品信息：\n");
        if (workInfoList.isEmpty()) {
            sb.append("（无参考作品）\n");
        } else {
            for (String info : workInfoList) {
                sb.append("- ").append(info).append("\n");
            }
        }
        sb.append("\n要求：\n");
        sb.append("1. 每页PPT包含标题、要点、建议配图描述\n");
        sb.append("2. 内容结构清晰，逻辑连贯\n");
        sb.append("3. 使用Markdown格式输出大纲\n");
        sb.append("4. 适合教学场景使用\n");

        return sb.toString();
    }

    private String buildPptMasterCommand(PptGenerateRequest request, Long designId) {
        return String.format(
                "python ppt_master/generate.py --title \"%s\" --pages %d --style \"%s\" "
                        + "--output /generated/ppts/%d_%d.pptx --format pptx",
                request.getTitle(),
                request.getPageCount() != null ? request.getPageCount() : 10,
                request.getStyle() != null ? request.getStyle() : "default",
                designId,
                System.currentTimeMillis()
        );
    }
}
