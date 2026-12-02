package com.factorypulse.users.service;

import com.factorypulse.audit.service.AuditService;
import com.factorypulse.common.dto.PageResponse;
import com.factorypulse.common.enums.RoleName;
import com.factorypulse.common.exception.BusinessException;
import com.factorypulse.common.exception.ResourceNotFoundException;
import com.factorypulse.users.dto.UserDtos;
import com.factorypulse.users.entity.Role;
import com.factorypulse.users.entity.User;
import com.factorypulse.users.repository.RoleRepository;
import com.factorypulse.users.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public UserServiceImpl(UserRepository userRepository, RoleRepository roleRepository,
                           PasswordEncoder passwordEncoder, AuditService auditService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<UserDtos.UserResponse> search(String search, Pageable pageable) {
        String term = search == null ? "" : search.trim();
        Page<User> page = userRepository.search(term, pageable);
        return PageResponse.from(page, UserDtos.UserResponse::from);
    }

    @Override
    @Transactional(readOnly = true)
    public UserDtos.UserResponse get(Long id) {
        return UserDtos.UserResponse.from(find(id));
    }

    @Override
    @Transactional
    public UserDtos.UserResponse create(UserDtos.CreateUserRequest request) {
        if (userRepository.existsByUsernameIgnoreCase(request.username())) {
            throw new BusinessException("Username already exists");
        }
        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new BusinessException("Email already exists");
        }
        User user = new User();
        user.setUsername(request.username().trim());
        user.setEmail(request.email().trim().toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        user.setPhone(request.phone());
        user.setEnabled(request.enabled() == null || request.enabled());
        user.setRoles(resolveRoles(request.roles()));
        userRepository.save(user);
        auditService.record("USER_CREATE", "User", String.valueOf(user.getId()), "Created user " + user.getUsername());
        return UserDtos.UserResponse.from(user);
    }

    @Override
    @Transactional
    public UserDtos.UserResponse update(Long id, UserDtos.UpdateUserRequest request) {
        User user = find(id);
        if (!user.getEmail().equalsIgnoreCase(request.email())
                && userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new BusinessException("Email already exists");
        }
        user.setEmail(request.email().trim().toLowerCase());
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        user.setPhone(request.phone());
        user.setRoles(resolveRoles(request.roles()));
        if (request.enabled() != null) {
            user.setEnabled(request.enabled());
        }
        if (request.accountLocked() != null) {
            user.setAccountLocked(request.accountLocked());
        }
        userRepository.save(user);
        auditService.record("USER_UPDATE", "User", String.valueOf(user.getId()), "Updated user " + user.getUsername());
        return UserDtos.UserResponse.from(user);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        User user = find(id);
        if (user.getUsername().equalsIgnoreCase(SecurityContextHolder.getContext().getAuthentication().getName())) {
            throw new BusinessException("You cannot delete your own account");
        }
        userRepository.delete(user);
        auditService.record("USER_DELETE", "User", String.valueOf(id), "Deleted user " + user.getUsername());
    }

    @Override
    @Transactional
    public void resetPassword(Long id, UserDtos.PasswordUpdateRequest request) {
        User user = find(id);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        userRepository.save(user);
        auditService.record("PASSWORD_RESET", "User", String.valueOf(id), "Admin reset password for " + user.getUsername());
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserDtos.RoleResponse> roles() {
        return roleRepository.findAllByOrderByNameAsc().stream().map(UserDtos.RoleResponse::from).toList();
    }

    @Override
    @Transactional
    public UserDtos.RoleResponse createRole(UserDtos.RoleRequest request) {
        if (roleRepository.existsByName(request.name())) {
            throw new BusinessException("Role already exists");
        }
        Role role = new Role();
        role.setName(request.name());
        role.setDescription(request.description());
        role.setPermissions(new HashSet<>(request.permissions()));
        roleRepository.save(role);
        auditService.record("ROLE_CREATE", "Role", String.valueOf(role.getId()), "Created role " + role.getName());
        return UserDtos.RoleResponse.from(role);
    }

    @Override
    @Transactional
    public UserDtos.RoleResponse updateRole(Long id, UserDtos.RoleRequest request) {
        Role role = roleRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Role", id));
        if (role.getName() != request.name() && roleRepository.existsByName(request.name())) {
            throw new BusinessException("Role already exists");
        }
        role.setName(request.name());
        role.setDescription(request.description());
        role.setPermissions(new HashSet<>(request.permissions()));
        roleRepository.save(role);
        auditService.record("ROLE_UPDATE", "Role", String.valueOf(id), "Updated role " + role.getName());
        return UserDtos.RoleResponse.from(role);
    }

    @Override
    @Transactional
    public void deleteRole(Long id) {
        Role role = roleRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Role", id));
        if (userRepository.countByRoleId(id) > 0) {
            throw new BusinessException("Role is assigned to users and cannot be deleted");
        }
        if (role.getName() == RoleName.ADMIN) {
            throw new BusinessException("The administrator role is protected");
        }
        roleRepository.delete(role);
        auditService.record("ROLE_DELETE", "Role", String.valueOf(id), "Deleted role " + role.getName());
    }

    private User find(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User", id));
    }

    private Set<Role> resolveRoles(Set<RoleName> roleNames) {
        Set<Role> roles = new HashSet<>();
        for (RoleName roleName : roleNames) {
            roles.add(roleRepository.findByName(roleName)
                    .orElseThrow(() -> new BusinessException("Unknown role: " + roleName)));
        }
        return roles;
    }
}
