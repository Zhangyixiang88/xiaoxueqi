package com.eduresource.service;

import com.eduresource.exception.BusinessException;
import com.eduresource.exception.ErrorCode;
import com.eduresource.model.dto.PageResponse;
import com.eduresource.model.entity.Notification;
import com.eduresource.model.enums.NotificationType;
import com.eduresource.model.vo.NotificationVO;
import com.eduresource.repository.NotificationRepository;
import com.eduresource.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final SecurityUtils securityUtils;

    /**
     * 创建一条通知
     */
    @Transactional
    public NotificationVO createNotification(Long userId, NotificationType type, String title,
                                              String message, String targetType, Long targetId) {
        Notification notification = Notification.builder()
                .userId(userId)
                .type(type)
                .title(title)
                .message(message)
                .targetType(targetType)
                .targetId(targetId)
                .isRead(false)
                .build();

        notification = notificationRepository.save(notification);
        log.info("Notification created: id={}, userId={}, type={}, title={}",
                notification.getId(), userId, type, title);

        return mapToVO(notification);
    }

    /**
     * 批量创建通知（给多个用户）
     */
    @Transactional
    public void createNotificationForUsers(List<Long> userIds, NotificationType type, String title,
                                            String message, String targetType, Long targetId) {
        List<Notification> notifications = userIds.stream()
                .map(userId -> Notification.builder()
                        .userId(userId)
                        .type(type)
                        .title(title)
                        .message(message)
                        .targetType(targetType)
                        .targetId(targetId)
                        .isRead(false)
                        .build())
                .collect(Collectors.toList());

        notificationRepository.saveAll(notifications);
        log.info("Batch notifications created: count={}, type={}, title={}",
                userIds.size(), type, title);
    }

    /**
     * 获取当前用户的未读通知数量
     */
    public long getUnreadCount() {
        Long userId = securityUtils.getCurrentUserId();
        return notificationRepository.countByUserIdAndIsReadFalse(userId);
    }

    /**
     * 获取当前用户的通知列表（分页）
     */
    public PageResponse<NotificationVO> getNotifications(int page, int size, Boolean unreadOnly) {
        Long userId = securityUtils.getCurrentUserId();
        Page<Notification> notifPage;

        if (Boolean.TRUE.equals(unreadOnly)) {
            notifPage = notificationRepository.findByUserIdAndIsReadFalseOrderByCreatedAtDesc(
                    userId, PageRequest.of(page, size));
        } else {
            notifPage = notificationRepository.findByUserIdOrderByCreatedAtDesc(
                    userId, PageRequest.of(page, size));
        }

        List<NotificationVO> vos = notifPage.getContent().stream()
                .map(this::mapToVO)
                .collect(Collectors.toList());

        return PageResponse.<NotificationVO>builder()
                .content(vos)
                .totalElements(notifPage.getTotalElements())
                .totalPages(notifPage.getTotalPages())
                .number(page)
                .size(size)
                .build();
    }

    /**
     * 标记单条通知为已读
     */
    @Transactional
    public void markAsRead(Long notificationId) {
        Long userId = securityUtils.getCurrentUserId();
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND,
                        "通知不存在"));

        if (!notification.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED, "无权操作此通知");
        }

        notification.setIsRead(true);
        notificationRepository.save(notification);
    }

    /**
     * 标记当前用户所有通知为已读
     */
    @Transactional
    public void markAllAsRead() {
        Long userId = securityUtils.getCurrentUserId();
        Page<Notification> page = notificationRepository.findByUserIdAndIsReadFalseOrderByCreatedAtDesc(
                userId, PageRequest.of(0, 100));

        for (Notification n : page.getContent()) {
            n.setIsRead(true);
        }
        notificationRepository.saveAll(page.getContent());
    }

    private NotificationVO mapToVO(Notification notification) {
        return NotificationVO.builder()
                .id(notification.getId())
                .userId(notification.getUserId())
                .type(notification.getType().name())
                .title(notification.getTitle())
                .message(notification.getMessage())
                .targetType(notification.getTargetType())
                .targetId(notification.getTargetId())
                .isRead(notification.getIsRead())
                .createdAt(notification.getCreatedAt())
                .build();
    }
}
