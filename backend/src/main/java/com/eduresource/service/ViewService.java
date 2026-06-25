package com.eduresource.service;

import com.eduresource.exception.BusinessException;
import com.eduresource.exception.ErrorCode;
import com.eduresource.model.dto.ViewRecordRequest;
import com.eduresource.model.entity.ViewLog;
import com.eduresource.model.enums.CommentTargetType;
import com.eduresource.model.vo.ViewRecordVO;
import com.eduresource.repository.ResourceRepository;
import com.eduresource.repository.ViewLogRepository;
import com.eduresource.repository.WorkRepository;
import com.eduresource.security.SecurityUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ViewService {

    private final ViewLogRepository viewLogRepository;
    private final ResourceRepository resourceRepository;
    private final WorkRepository workRepository;
    private final SecurityUtils securityUtils;

    @Transactional
    public ViewRecordVO recordView(ViewRecordRequest request, HttpServletRequest httpRequest) {
        CommentTargetType targetType;
        try {
            targetType = CommentTargetType.valueOf(request.getTargetType().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.STATUS_ILLEGAL, "无效的目标类型：" + request.getTargetType());
        }

        Long userId = securityUtils.getCurrentUserId();
        LocalDate today = LocalDate.now();

        Optional<ViewLog> existingView;

        if (userId != null) {
            existingView = viewLogRepository.findByUserIdAndTargetTypeAndTargetIdAndViewDate(
                    userId, targetType, request.getTargetId(), today);
        } else {
            String ip = getClientIp(httpRequest);
            existingView = viewLogRepository.findByIpAddressAndTargetTypeAndTargetIdAndViewDate(
                    ip, targetType, request.getTargetId(), today);
        }

        if (existingView.isEmpty()) {
            ViewLog viewLog = ViewLog.builder()
                    .userId(userId)
                    .ipAddress(userId == null ? getClientIp(httpRequest) : null)
                    .targetType(targetType)
                    .targetId(request.getTargetId())
                    .viewDate(today)
                    .build();
            viewLogRepository.save(viewLog);

            incrementTargetViewCount(targetType, request.getTargetId());
        }

        long count = viewLogRepository.countByTarget(targetType, request.getTargetId());
        return ViewRecordVO.builder()
                .viewCount(count)
                .build();
    }

    public ViewRecordVO getViewCount(String targetType, Long targetId) {
        CommentTargetType tt;
        try {
            tt = CommentTargetType.valueOf(targetType.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.STATUS_ILLEGAL, "无效的目标类型：" + targetType);
        }

        long count = viewLogRepository.countByTarget(tt, targetId);
        return ViewRecordVO.builder()
                .viewCount(count)
                .build();
    }

    public List<Map<String, Object>> getTopViewed(String targetType, int limit) {
        CommentTargetType tt;
        try {
            tt = CommentTargetType.valueOf(targetType.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.STATUS_ILLEGAL, "无效的目标类型：" + targetType);
        }

        List<Object[]> results = viewLogRepository.findTopViewed(tt, PageRequest.of(0, limit));
        return results.stream()
                .map(row -> Map.<String, Object>of("targetId", (Long) row[0], "count", (Long) row[1]))
                .collect(Collectors.toList());
    }

    private void incrementTargetViewCount(CommentTargetType targetType, Long targetId) {
        switch (targetType) {
            case RESOURCE:
                resourceRepository.findById(targetId).ifPresent(resource -> {
                    resource.setViewCount(resource.getViewCount() + 1);
                    resourceRepository.save(resource);
                });
                break;
            case WORK:
                workRepository.findById(targetId).ifPresent(work -> {
                    work.setViewCount(work.getViewCount() + 1);
                    workRepository.save(work);
                });
                break;
        }
    }

    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("X-Real-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }
}
