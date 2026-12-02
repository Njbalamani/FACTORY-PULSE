package com.factorypulse.audit.service;

import com.factorypulse.audit.dto.AuditDtos;
import com.factorypulse.audit.entity.AuditLog;
import com.factorypulse.audit.repository.AuditLogRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuditServiceImplTest {

    @Mock private AuditLogRepository auditLogRepository;

    @InjectMocks private AuditServiceImpl service;

    @Captor private ArgumentCaptor<AuditLog> auditCaptor;

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private void authenticateAs(String username) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(username, null, List.of()));
    }

    @Test
    void recordPersistsAuthenticatedUsername() {
        authenticateAs("alice");

        service.record("WORK_ORDER_CREATE", "WorkOrder", "42", "Created work order");

        verify(auditLogRepository).save(auditCaptor.capture());
        AuditLog saved = auditCaptor.getValue();
        assertThat(saved.getUsername()).isEqualTo("alice");
        assertThat(saved.getAction()).isEqualTo("WORK_ORDER_CREATE");
        assertThat(saved.getEntityType()).isEqualTo("WorkOrder");
        assertThat(saved.getEntityId()).isEqualTo("42");
        assertThat(saved.getDetails()).isEqualTo("Created work order");
    }

    @Test
    void recordUsesSystemWhenUnauthenticated() {
        service.record("SEED", "System", null, "runtime seed");

        verify(auditLogRepository).save(auditCaptor.capture());
        assertThat(auditCaptor.getValue().getUsername()).isEqualTo("system");
    }

    @Test
    void recordSwallowsRepositoryFailure() {
        doThrow(new RuntimeException("db down")).when(auditLogRepository).save(any());

        assertThatCode(() -> service.record("ACTION", "Entity", "1", "details")).doesNotThrowAnyException();
    }

    @Test
    void recordRequestPersistsHttpMetadata() {
        authenticateAs("bob");

        service.recordRequest("REQUEST", "GET /api/orders", "GET", "/api/orders", 200, 15L);

        verify(auditLogRepository).save(auditCaptor.capture());
        AuditLog saved = auditCaptor.getValue();
        assertThat(saved.getUsername()).isEqualTo("bob");
        assertThat(saved.getAction()).isEqualTo("REQUEST");
        assertThat(saved.getHttpMethod()).isEqualTo("GET");
        assertThat(saved.getPath()).isEqualTo("/api/orders");
        assertThat(saved.getStatusCode()).isEqualTo(200);
        assertThat(saved.getDurationMs()).isEqualTo(15L);
    }

    @Test
    void recordRequestSwallowsRepositoryFailure() {
        doThrow(new RuntimeException("db down")).when(auditLogRepository).save(any());

        assertThatCode(() -> service.recordRequest("REQUEST", "details", "POST", "/api/x", 500, 1L))
                .doesNotThrowAnyException();
    }

    @Test
    void searchTrimsAndDelegates() {
        Pageable pageable = PageRequest.of(0, 10);
        AuditLog log = new AuditLog();
        log.setId(1L);
        log.setAction("LOGIN");
        when(auditLogRepository.filter(eq("login"), eq("alice"), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(log), pageable, 1));

        AuditDtos.AuditResponse response = service.search(" login ", "alice", pageable).content().get(0);

        assertThat(response.action()).isEqualTo("LOGIN");
    }
}
