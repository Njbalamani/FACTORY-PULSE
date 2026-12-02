package com.factorypulse.users.service;

import com.factorypulse.common.dto.PageResponse;
import com.factorypulse.users.dto.UserDtos;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface UserService {

    PageResponse<UserDtos.UserResponse> search(String search, Pageable pageable);

    UserDtos.UserResponse get(Long id);

    UserDtos.UserResponse create(UserDtos.CreateUserRequest request);

    UserDtos.UserResponse update(Long id, UserDtos.UpdateUserRequest request);

    void delete(Long id);

    void resetPassword(Long id, UserDtos.PasswordUpdateRequest request);

    List<UserDtos.RoleResponse> roles();

    UserDtos.RoleResponse createRole(UserDtos.RoleRequest request);

    UserDtos.RoleResponse updateRole(Long id, UserDtos.RoleRequest request);

    void deleteRole(Long id);
}
