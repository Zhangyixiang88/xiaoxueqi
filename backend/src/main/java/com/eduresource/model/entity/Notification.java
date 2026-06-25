package com.eduresource.model.entity;

import com.eduresource.model.enums.NotificationType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "notification")
@EntityListeners(AuditingEntityListener.class)
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 接收通知的用户ID */
    @Column(name = "user_id", nullable = false)
    private Long userId;

    /** 通知类型 */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private NotificationType type;

    /** 通知标题 */
    @Column(nullable = false, length = 200)
    private String title;

    /** 通知内容 */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String message;

    /** 关联目标类型 (RESOURCE / WORK) */
    @Column(name = "target_type", length = 20)
    private String targetType;

    /** 关联目标ID */
    @Column(name = "target_id")
    private Long targetId;

    /** 是否已读 */
    @Column(name = "is_read", nullable = false)
    @Builder.Default
    private Boolean isRead = false;

    @CreatedDate
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
