package com.eduresource.service;

import com.eduresource.model.dto.PageResponse;
import com.eduresource.model.entity.AuditLog;
import com.eduresource.model.entity.SysUser;
import com.eduresource.model.enums.AuditAction;
import com.eduresource.model.vo.AuditLogVO;
import com.eduresource.repository.AuditLogRepository;
import com.eduresource.repository.SysUserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final SysUserRepository sysUserRepository;

    @Transactional
    public void log(Long userId, String targetType, Long targetId, AuditAction action, String detail, String ipAddress) {
        AuditLog auditLog = AuditLog.builder()
                .userId(userId)
                .targetType(targetType)
                .targetId(targetId)
                .action(action)
                .detail(detail)
                .ipAddress(ipAddress)
                .build();

        auditLogRepository.save(auditLog);
        log.info("Audit log created: action={}, userId={}, targetType={}, targetId={}", action, userId, targetType, targetId);
    }

    public PageResponse<AuditLogVO> getAuditLogs(int page, int size) {
        Page<AuditLog> logPage = auditLogRepository.findAllByOrderByCreatedAtDesc(
                PageRequest.of(page, size));

        List<AuditLogVO> vos = logPage.getContent().stream()
                .map(this::mapToVO)
                .collect(Collectors.toList());

        return PageResponse.<AuditLogVO>builder()
                .content(vos)
                .totalElements(logPage.getTotalElements())
                .totalPages(logPage.getTotalPages())
                .number(page)
                .size(size)
                .build();
    }

    public PageResponse<AuditLogVO> getUserAuditLogs(Long userId, int page, int size) {
        Page<AuditLog> logPage = auditLogRepository.findByUserIdOrderByCreatedAtDesc(
                userId, PageRequest.of(page, size));

        List<AuditLogVO> vos = logPage.getContent().stream()
                .map(this::mapToVO)
                .collect(Collectors.toList());

        return PageResponse.<AuditLogVO>builder()
                .content(vos)
                .totalElements(logPage.getTotalElements())
                .totalPages(logPage.getTotalPages())
                .number(page)
                .size(size)
                .build();
    }

    public PageResponse<AuditLogVO> getTargetAuditLogs(String targetType, Long targetId, int page, int size) {
        Page<AuditLog> logPage = auditLogRepository.findByTargetTypeAndTargetId(
                targetType, targetId,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));

        List<AuditLogVO> vos = logPage.getContent().stream()
                .map(this::mapToVO)
                .collect(Collectors.toList());

        return PageResponse.<AuditLogVO>builder()
                .content(vos)
                .totalElements(logPage.getTotalElements())
                .totalPages(logPage.getTotalPages())
                .number(page)
                .size(size)
                .build();
    }

    private AuditLogVO mapToVO(AuditLog auditLog) {
        String username = null;
        if (auditLog.getUserId() != null) {
            username = sysUserRepository.findById(auditLog.getUserId())
                    .map(SysUser::getNickname)
                    .orElse(null);
        }

        return AuditLogVO.builder()
                .id(auditLog.getId())
                .userId(auditLog.getUserId())
                .username(username)
                .targetType(auditLog.getTargetType())
                .targetId(auditLog.getTargetId())
                .action(auditLog.getAction().name())
                .detail(auditLog.getDetail())
                .ipAddress(auditLog.getIpAddress())
                .createdAt(auditLog.getCreatedAt())
                .build();
    }
}
