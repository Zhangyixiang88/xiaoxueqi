package com.eduresource.model.enums;

/**
 * 通知类型枚举
 */
public enum NotificationType {
    /** 资源/作品已提交审核 */
    SUBMITTED,
    /** 审核通过 */
    APPROVED,
    /** 审核驳回 */
    REJECTED,
    /** 已发布 */
    PUBLISHED,
    /** 系统通知 */
    SYSTEM
}
