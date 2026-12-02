package com.factorypulse.notifications.service;

import com.factorypulse.common.dto.PageResponse;
import com.factorypulse.common.enums.NotificationSeverity;
import com.factorypulse.common.enums.NotificationType;
import com.factorypulse.common.enums.RoleName;
import com.factorypulse.common.exception.ResourceNotFoundException;
import com.factorypulse.notifications.dto.NotificationDtos;
import com.factorypulse.notifications.entity.Notification;
import com.factorypulse.notifications.repository.NotificationRepository;
import com.factorypulse.users.entity.User;
import com.factorypulse.users.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public NotificationServiceImpl(NotificationRepository notificationRepository, UserRepository userRepository,
                                   SimpMessagingTemplate messagingTemplate) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.messagingTemplate = messagingTemplate;
    }

    @Override
    @Transactional
    public void notifyUser(String username, String title, String message, NotificationType type,
                           NotificationSeverity severity, String link) {
        userRepository.findByUsernameIgnoreCase(username).ifPresent(user ->
                createAndSend(user, title, message, type, severity, link));
    }

    @Override
    @Transactional
    public void notifyRole(RoleName roleName, String title, String message, NotificationType type,
                           NotificationSeverity severity, String link) {
        userRepository.findEnabledByRoleName(roleName)
                .forEach(user -> createAndSend(user, title, message, type, severity, link));
    }

    @Override
    @Transactional
    public void notifyAll(String title, String message, NotificationType type,
                          NotificationSeverity severity, String link) {
        userRepository.findByEnabledTrue().forEach(user ->
                createAndSend(user, title, message, type, severity, link));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<NotificationDtos.NotificationResponse> currentUserNotifications(boolean unreadOnly,
                                                                                        Pageable pageable) {
        String username = currentUsername();
        Page<Notification> page = unreadOnly
                ? notificationRepository.findByRecipientUsernameAndReadFalseOrderByCreatedAtDesc(username, pageable)
                : notificationRepository.findByRecipientUsernameOrderByCreatedAtDesc(username, pageable);
        return PageResponse.from(page, NotificationDtos.NotificationResponse::from);
    }

    @Override
    @Transactional(readOnly = true)
    public long unreadCount() {
        return notificationRepository.countByRecipientUsernameAndReadFalse(currentUsername());
    }

    @Override
    @Transactional
    public void markRead(Long id) {
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification", id));
        if (!notification.getRecipient().getUsername().equals(currentUsername())) {
            throw new ResourceNotFoundException("Notification", id);
        }
        notification.setRead(true);
        notificationRepository.save(notification);
    }

    @Override
    @Transactional
    public void markAllRead() {
        notificationRepository.markAllRead(currentUsername());
    }

    private void createAndSend(User user, String title, String message, NotificationType type,
                               NotificationSeverity severity, String link) {
        Notification notification = new Notification();
        notification.setRecipient(user);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setType(type);
        notification.setSeverity(severity);
        notification.setLink(link);
        notificationRepository.save(notification);
        messagingTemplate.convertAndSend("/topic/users/" + user.getUsername() + "/notifications",
                NotificationDtos.NotificationResponse.from(notification));
    }

    private String currentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }
}
