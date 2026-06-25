package com.eduresource.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLogVO {
    private Long id;
    private Long userId;
    private String username;
    private String targetType;
    private Long targetId;
    private String action;
    private String detail;
    private String ipAddress;
    private LocalDateTime createdAt;
}
