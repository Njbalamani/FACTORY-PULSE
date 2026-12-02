package com.factorypulse.auth.service;

import com.factorypulse.audit.service.AuditService;
import com.factorypulse.auth.dto.AuthDtos;
import com.factorypulse.common.exception.BusinessException;
import com.factorypulse.security.CustomUserDetailsService;
import com.factorypulse.security.JwtService;
import com.factorypulse.users.dto.UserDtos;
import com.factorypulse.users.entity.User;
import com.factorypulse.users.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class AuthServiceImpl implements AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public AuthServiceImpl(AuthenticationManager authenticationManager, UserRepository userRepository,
                           JwtService jwtService, CustomUserDetailsService userDetailsService,
                           PasswordEncoder passwordEncoder, AuditService auditService) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    @Override
    @Transactional
    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username().trim(), request.password()));
        User user = userRepository.findByUsernameIgnoreCase(authentication.getName())
                .orElseThrow(() -> new BusinessException("User not found", HttpStatus.UNAUTHORIZED));
        user.setLastLoginAt(Instant.now());
        userRepository.save(user);
        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getUsername());
        auditService.record("LOGIN", "User", String.valueOf(user.getId()), "Successful login for " + user.getUsername());
        return response(user, userDetails);
    }

    @Override
    @Transactional(readOnly = true)
    public AuthDtos.AuthResponse refresh(AuthDtos.RefreshRequest request) {
        String username = jwtService.extractRefreshUsername(request.refreshToken());
        User user = userRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new BusinessException("User not found", HttpStatus.UNAUTHORIZED));
        if (!user.isEnabled() || user.isAccountLocked()) {
            throw new BusinessException("Account is disabled or locked", HttpStatus.UNAUTHORIZED);
        }
        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getUsername());
        return response(user, userDetails);
    }

    @Override
    @Transactional(readOnly = true)
    public UserDtos.UserResponse currentUser() {
        return UserDtos.UserResponse.from(currentUserEntity());
    }

    @Override
    @Transactional
    public void changePassword(AuthDtos.ChangePasswordRequest request) {
        User user = currentUserEntity();
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BusinessException("Current password is incorrect");
        }
        if (request.currentPassword().equals(request.newPassword())) {
            throw new BusinessException("New password must be different from the current password");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        auditService.record("PASSWORD_CHANGE", "User", String.valueOf(user.getId()), "Password changed");
    }

    private AuthDtos.AuthResponse response(User user, UserDetails userDetails) {
        return new AuthDtos.AuthResponse(jwtService.generateAccessToken(userDetails),
                jwtService.generateRefreshToken(userDetails), "Bearer", jwtService.accessTokenSeconds(),
                UserDtos.UserResponse.from(user));
    }

    private User currentUserEntity() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new BusinessException("Authentication required", HttpStatus.UNAUTHORIZED);
        }
        return userRepository.findByUsernameIgnoreCase(authentication.getName())
                .orElseThrow(() -> new BusinessException("User not found", HttpStatus.UNAUTHORIZED));
    }
}
