package com.factorypulse.users.dto;

import com.factorypulse.common.enums.Permission;
import com.factorypulse.common.enums.RoleName;
import com.factorypulse.users.entity.Role;
import com.factorypulse.users.entity.User;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.Comparator;
import java.util.Set;
import java.util.stream.Collectors;

public final class UserDtos {

    private UserDtos() {
    }

    public record RoleResponse(Long id, RoleName name, String description, Set<Permission> permissions) {
        public static RoleResponse from(Role role) {
            return new RoleResponse(role.getId(), role.getName(), role.getDescription(), role.getPermissions());
        }
    }

    public record UserResponse(
            Long id,
            String username,
            String email,
            String firstName,
            String lastName,
            String fullName,
            String phone,
            boolean enabled,
            boolean accountLocked,
            Instant lastLoginAt,
            Set<RoleResponse> roles,
            Instant createdAt
    ) {
        public static UserResponse from(User user) {
            return new UserResponse(user.getId(), user.getUsername(), user.getEmail(), user.getFirstName(),
                    user.getLastName(), user.getFullName(), user.getPhone(), user.isEnabled(), user.isAccountLocked(),
                    user.getLastLoginAt(),
                    user.getRoles().stream().sorted(Comparator.comparing(r -> r.getName().name()))
                            .map(RoleResponse::from).collect(Collectors.toSet()),
                    user.getCreatedAt());
        }
    }

    public record CreateUserRequest(
            @NotBlank @Size(max = 60) String username,
            @NotBlank @Email @Size(max = 160) String email,
            @NotBlank @Size(min = 8, max = 100) String password,
            @NotBlank @Size(max = 80) String firstName,
            @NotBlank @Size(max = 80) String lastName,
            @Size(max = 30) String phone,
            @NotEmpty Set<RoleName> roles,
            Boolean enabled
    ) {
    }

    public record UpdateUserRequest(
            @NotBlank @Email @Size(max = 160) String email,
            @NotBlank @Size(max = 80) String firstName,
            @NotBlank @Size(max = 80) String lastName,
            @Size(max = 30) String phone,
            @NotEmpty Set<RoleName> roles,
            Boolean enabled,
            Boolean accountLocked
    ) {
    }

    public record PasswordUpdateRequest(@NotBlank @Size(min = 8, max = 100) String password) {
    }

    public record RoleRequest(
            @NotNull RoleName name,
            @NotBlank @Size(max = 200) String description,
            @NotNull Set<Permission> permissions
    ) {
    }
}
