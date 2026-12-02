package com.factorypulse.auth.service;

import com.factorypulse.auth.dto.AuthDtos;
import com.factorypulse.users.dto.UserDtos;

public interface AuthService {

    AuthDtos.AuthResponse login(AuthDtos.LoginRequest request);

    AuthDtos.AuthResponse refresh(AuthDtos.RefreshRequest request);

    UserDtos.UserResponse currentUser();

    void changePassword(AuthDtos.ChangePasswordRequest request);
}
