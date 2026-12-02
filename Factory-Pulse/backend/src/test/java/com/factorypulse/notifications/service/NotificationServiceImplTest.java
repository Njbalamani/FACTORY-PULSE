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
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceImplTest {

    @Mock private NotificationRepository notificationRepository;
    @Mock private UserRepository userRepository;
    @Mock private SimpMessagingTemplate messagingTemplate;

    @InjectMocks private NotificationServiceImpl service;

    private User alice;

    @BeforeEach
    void setUp() {
        alice = new User();
        alice.setId(1L);
        alice.setUsername("alice");
        alice.setEmail("alice@example.com");
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private void authenticateAs(String username) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(username, null, List.of()));
    }

    @Test
    void notifyUserIgnoresUnknownUsername() {
        when(userRepository.findByUsernameIgnoreCase("ghost")).thenReturn(Optional.empty());

        service.notifyUser("ghost", "Title", "Message", NotificationType.SYSTEM,
                NotificationSeverity.INFO, "/home");

        verify(notificationRepository, never()).save(any());
        verify(messagingTemplate, never()).convertAndSend(anyString(), any(Object.class));
    }

    @Test
    void notifyUserPersistsAndPushesToUserTopic() {
        when(userRepository.findByUsernameIgnoreCase("alice")).thenReturn(Optional.of(alice));

        service.notifyUser("alice", "Low stock", "Steel is low", NotificationType.LOW_STOCK,
                NotificationSeverity.WARNING, "/inventory");

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        Notification saved = captor.getValue();
        assertThat(saved.getRecipient()).isSameAs(alice);
        assertThat(saved.getTitle()).isEqualTo("Low stock");
        assertThat(saved.getType()).isEqualTo(NotificationType.LOW_STOCK);
        assertThat(saved.getSeverity()).isEqualTo(NotificationSeverity.WARNING);
        assertThat(saved.isRead()).isFalse();
        verify(messagingTemplate).convertAndSend(eq("/topic/users/alice/notifications"),
                any(NotificationDtos.NotificationResponse.class));
    }

    @Test
    void notifyRoleFansOutToEnabledUsers() {
        User bob = new User();
        bob.setId(2L);
        bob.setUsername("bob");
        when(userRepository.findEnabledByRoleName(RoleName.WAREHOUSE_MANAGER)).thenReturn(List.of(alice, bob));

        service.notifyRole(RoleName.WAREHOUSE_MANAGER, "Title", "Message", NotificationType.LOW_STOCK,
                NotificationSeverity.WARNING, "/inventory");

        verify(notificationRepository, times(2)).save(any(Notification.class));
        verify(messagingTemplate).convertAndSend(eq("/topic/users/alice/notifications"),
                any(NotificationDtos.NotificationResponse.class));
        verify(messagingTemplate).convertAndSend(eq("/topic/users/bob/notifications"),
                any(NotificationDtos.NotificationResponse.class));
    }

    @Test
    void notifyAllSendsToEveryEnabledUser() {
        when(userRepository.findByEnabledTrue()).thenReturn(List.of(alice));

        service.notifyAll("Maintenance window", "Plant closes at 6pm", NotificationType.SYSTEM,
                NotificationSeverity.INFO, "/home");

        verify(notificationRepository).save(any(Notification.class));
        verify(messagingTemplate).convertAndSend(eq("/topic/users/alice/notifications"),
                any(NotificationDtos.NotificationResponse.class));
    }

    @Test
    void unreadCountUsesAuthenticatedUsername() {
        authenticateAs("alice");
        when(notificationRepository.countByRecipientUsernameAndReadFalse("alice")).thenReturn(3L);

        assertThat(service.unreadCount()).isEqualTo(3L);
    }

    @Test
    void currentUserNotificationsUsesUnreadQueryWhenRequested() {
        authenticateAs("alice");
        Notification notification = new Notification();
        notification.setId(11L);
        notification.setTitle("Alert");
        notification.setMessage("Body");
        notification.setType(NotificationType.SYSTEM);
        notification.setSeverity(NotificationSeverity.INFO);
        when(notificationRepository.findByRecipientUsernameAndReadFalseOrderByCreatedAtDesc(
                eq("alice"), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(notification), PageRequest.of(0, 20), 1));

        PageResponse<NotificationDtos.NotificationResponse> response =
                service.currentUserNotifications(true, PageRequest.of(0, 20));

        assertThat(response.content()).hasSize(1);
        assertThat(response.content().get(0).title()).isEqualTo("Alert");
        verify(notificationRepository, never())
                .findByRecipientUsernameOrderByCreatedAtDesc(anyString(), any(Pageable.class));
    }

    @Test
    void markReadRejectsNotificationBelongingToAnotherUser() {
        authenticateAs("bob");
        Notification notification = new Notification();
        notification.setId(11L);
        notification.setRecipient(alice);
        when(notificationRepository.findById(11L)).thenReturn(Optional.of(notification));

        assertThatThrownBy(() -> service.markRead(11L))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(notificationRepository, never()).save(any());
    }

    @Test
    void markReadSetsReadFlag() {
        authenticateAs("alice");
        Notification notification = new Notification();
        notification.setId(11L);
        notification.setRecipient(alice);
        when(notificationRepository.findById(11L)).thenReturn(Optional.of(notification));

        service.markRead(11L);

        assertThat(notification.isRead()).isTrue();
        verify(notificationRepository).save(notification);
    }

    @Test
    void markReadRejectsMissingNotification() {
        when(notificationRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.markRead(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void markAllReadDelegatesToRepositoryForCurrentUser() {
        authenticateAs("alice");

        service.markAllRead();

        verify(notificationRepository).markAllRead("alice");
    }
}
