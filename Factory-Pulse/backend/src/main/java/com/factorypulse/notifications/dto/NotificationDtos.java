package com.factorypulse.notifications.dto;

import com.factorypulse.common.enums.NotificationSeverity;
import com.factorypulse.common.enums.NotificationType;
import com.factorypulse.notifications.entity.Notification;

import java.time.Instant;

public final class NotificationDtos {

    private NotificationDtos() {
    }

    public record NotificationResponse(
            Long id,
            String title,
            String message,
            NotificationType type,
            NotificationSeverity severity,
            boolean read,
            String link,
            Instant createdAt
    ) {
        public static NotificationResponse from(Notification notification) {
            return new NotificationResponse(notification.getId(), notification.getTitle(), notification.getMessage(),
                    notification.getType(), notification.getSeverity(), notification.isRead(), notification.getLink(),
                    notification.getCreatedAt());
        }
    }

    public record UnreadCount(long count) {
    }
}
