package com.factorypulse.notifications.repository;

import com.factorypulse.notifications.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    Page<Notification> findByRecipientUsernameOrderByCreatedAtDesc(String username, Pageable pageable);

    Page<Notification> findByRecipientUsernameAndReadFalseOrderByCreatedAtDesc(String username, Pageable pageable);

    long countByRecipientUsernameAndReadFalse(String username);

    @Modifying
    @Query("update Notification n set n.read = true where n.recipient.username = :username and n.read = false")
    int markAllRead(@Param("username") String username);
}
