package com.factorypulse.auth.service;

import com.factorypulse.audit.service.AuditService;
import com.factorypulse.auth.dto.AuthDtos;
import com.factorypulse.common.exception.BusinessException;
import com.factorypulse.security.CustomUserDetailsService;
import com.factorypulse.security.JwtService;
import com.factorypulse.users.entity.User;
import com.factorypulse.users.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock private AuthenticationManager authenticationManager;
    @Mock private UserRepository userRepository;
    @Mock private JwtService jwtService;
    @Mock private CustomUserDetailsService userDetailsService;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AuditService auditService;

    @InjectMocks private AuthServiceImpl service;

    private User alice;
    private UserDetails userDetails;

    @BeforeEach
    void setUp() {
        alice = new User();
        alice.setId(1L);
        alice.setUsername("alice");
        alice.setEmail("alice@example.com");
        alice.setPasswordHash("hash");
        alice.setFirstName("Alice");
        alice.setLastName("Smith");
        alice.setEnabled(true);

        userDetails = org.springframework.security.core.userdetails.User.withUsername("alice")
                .password("hash").authorities(List.of()).build();
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private void authenticateAs(String username) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(username, null, List.of()));
    }

    private void stubAuth(String username) {
        Authentication authentication = new UsernamePasswordAuthenticationToken(username, null, List.of());
        when(authenticationManager.authenticate(any())).thenReturn(authentication);
    }

    private void stubTokens() {
        when(jwtService.generateAccessToken(userDetails)).thenReturn("access-token");
        when(jwtService.generateRefreshToken(userDetails)).thenReturn("refresh-token");
        when(jwtService.accessTokenSeconds()).thenReturn(3600L);
    }

    @Test
    void loginReturnsTokensAndRecordsLogin() {
        stubAuth("alice");
        when(userRepository.findByUsernameIgnoreCase("alice")).thenReturn(Optional.of(alice));
        when(userDetailsService.loadUserByUsername("alice")).thenReturn(userDetails);
        stubTokens();

        AuthDtos.AuthResponse response = service.login(new AuthDtos.LoginRequest("alice", "secret"));

        assertThat(response.accessToken()).isEqualTo("access-token");
        assertThat(response.refreshToken()).isEqualTo("refresh-token");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresInSeconds()).isEqualTo(3600L);
        assertThat(response.user().username()).isEqualTo("alice");
        assertThat(alice.getLastLoginAt()).isNotNull();
        verify(userRepository).save(alice);
        verify(auditService).record(eq("LOGIN"), eq("User"), eq("1"), anyString());
    }

    @Test
    void loginFailsWhenUserDisappearedAfterAuthentication() {
        stubAuth("ghost");
        when(userRepository.findByUsernameIgnoreCase("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login(new AuthDtos.LoginRequest("ghost", "secret")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("User not found");
    }

    @Test
    void refreshRejectsDisabledAccount() {
        when(jwtService.extractRefreshUsername("refresh")).thenReturn("alice");
        alice.setEnabled(false);
        when(userRepository.findByUsernameIgnoreCase("alice")).thenReturn(Optional.of(alice));

        assertThatThrownBy(() -> service.refresh(new AuthDtos.RefreshRequest("refresh")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("disabled or locked");
    }

    @Test
    void refreshIssuesNewTokenPair() {
        when(jwtService.extractRefreshUsername("refresh")).thenReturn("alice");
        when(userRepository.findByUsernameIgnoreCase("alice")).thenReturn(Optional.of(alice));
        when(userDetailsService.loadUserByUsername("alice")).thenReturn(userDetails);
        stubTokens();

        AuthDtos.AuthResponse response = service.refresh(new AuthDtos.RefreshRequest("refresh"));

        assertThat(response.accessToken()).isEqualTo("access-token");
        assertThat(response.user().username()).isEqualTo("alice");
    }

    @Test
    void currentUserRequiresAuthentication() {
        assertThatThrownBy(() -> service.currentUser())
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Authentication required");
    }

    @Test
    void currentUserReturnsProfile() {
        authenticateAs("alice");
        when(userRepository.findByUsernameIgnoreCase("alice")).thenReturn(Optional.of(alice));

        assertThat(service.currentUser().username()).isEqualTo("alice");
    }

    @Test
    void changePasswordRejectsWrongCurrentPassword() {
        authenticateAs("alice");
        when(userRepository.findByUsernameIgnoreCase("alice")).thenReturn(Optional.of(alice));
        when(passwordEncoder.matches("wrong", "hash")).thenReturn(false);

        assertThatThrownBy(() -> service.changePassword(new AuthDtos.ChangePasswordRequest("wrong", "NewPass123")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Current password is incorrect");
        verify(userRepository, never()).save(any());
    }

    @Test
    void changePasswordRejectsUnchangedPassword() {
        authenticateAs("alice");
        when(userRepository.findByUsernameIgnoreCase("alice")).thenReturn(Optional.of(alice));
        when(passwordEncoder.matches("SamePass123", "hash")).thenReturn(true);

        assertThatThrownBy(() -> service.changePassword(new AuthDtos.ChangePasswordRequest("SamePass123",
                "SamePass123")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("different from the current password");
    }

    @Test
    void changePasswordStoresEncodedHash() {
        authenticateAs("alice");
        when(userRepository.findByUsernameIgnoreCase("alice")).thenReturn(Optional.of(alice));
        when(passwordEncoder.matches("OldPass123", "hash")).thenReturn(true);
        when(passwordEncoder.encode("NewPass123")).thenReturn("new-hash");

        service.changePassword(new AuthDtos.ChangePasswordRequest("OldPass123", "NewPass123"));

        assertThat(alice.getPasswordHash()).isEqualTo("new-hash");
        verify(userRepository).save(alice);
        verify(auditService).record(eq("PASSWORD_CHANGE"), eq("User"), eq("1"), anyString());
    }
}
