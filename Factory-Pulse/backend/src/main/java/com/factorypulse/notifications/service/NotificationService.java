package com.factorypulse.notifications.service;

import com.factorypulse.common.dto.PageResponse;
import com.factorypulse.common.enums.NotificationSeverity;
import com.factorypulse.common.enums.NotificationType;
import com.factorypulse.common.enums.RoleName;
import com.factorypulse.notifications.dto.NotificationDtos;
import org.springframework.data.domain.Pageable;

public interface NotificationService {

    void notifyUser(String username, String title, String message, NotificationType type,
                    NotificationSeverity severity, String link);

    void notifyRole(RoleName roleName, String title, String message, NotificationType type,
                    NotificationSeverity severity, String link);

    void notifyAll(String title, String message, NotificationType type,
                   NotificationSeverity severity, String link);

    PageResponse<NotificationDtos.NotificationResponse> currentUserNotifications(boolean unreadOnly,
                                                                                 Pageable pageable);

    long unreadCount();

    void markRead(Long id);

    void markAllRead();
}
