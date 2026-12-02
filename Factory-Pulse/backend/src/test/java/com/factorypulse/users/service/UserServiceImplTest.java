package com.factorypulse.users.service;

import com.factorypulse.audit.service.AuditService;
import com.factorypulse.common.enums.Permission;
import com.factorypulse.common.enums.RoleName;
import com.factorypulse.common.exception.BusinessException;
import com.factorypulse.common.exception.ResourceNotFoundException;
import com.factorypulse.users.dto.UserDtos;
import com.factorypulse.users.entity.Role;
import com.factorypulse.users.entity.User;
import com.factorypulse.users.repository.RoleRepository;
import com.factorypulse.users.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock private UserRepository userRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AuditService auditService;

    @InjectMocks private UserServiceImpl service;

    private Role operatorRole;
    private User alice;

    @BeforeEach
    void setUp() {
        operatorRole = new Role();
        operatorRole.setId(2L);
        operatorRole.setName(RoleName.PRODUCTION_OPERATOR);
        operatorRole.setDescription("Operator");
        operatorRole.setPermissions(Set.of(Permission.WORK_ORDER_READ));

        alice = new User();
        alice.setId(5L);
        alice.setUsername("alice");
        alice.setEmail("alice@example.com");
        alice.setPasswordHash("old-hash");
        alice.setFirstName("Alice");
        alice.setLastName("Smith");
        alice.setEnabled(true);
        alice.getRoles().add(operatorRole);
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private void authenticateAs(String username) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(username, null, List.of()));
    }

    private UserDtos.CreateUserRequest createRequest(Set<RoleName> roles) {
        return new UserDtos.CreateUserRequest("  alice  ", "Alice@Example.com", "Str0ngPass",
                " Alice ", " Smith ", "555-0100", roles, null);
    }

    @Test
    void createRejectsDuplicateUsername() {
        when(userRepository.existsByUsernameIgnoreCase("  alice  ")).thenReturn(true);

        assertThatThrownBy(() -> service.create(createRequest(Set.of(RoleName.PRODUCTION_OPERATOR))))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Username already exists");
        verify(userRepository, never()).save(any());
    }

    @Test
    void createRejectsDuplicateEmail() {
        when(userRepository.existsByUsernameIgnoreCase(anyString())).thenReturn(false);
        when(userRepository.existsByEmailIgnoreCase("Alice@Example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.create(createRequest(Set.of(RoleName.PRODUCTION_OPERATOR))))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Email already exists");
    }

    @Test
    void createRejectsUnknownRole() {
        when(userRepository.existsByUsernameIgnoreCase(anyString())).thenReturn(false);
        when(userRepository.existsByEmailIgnoreCase(anyString())).thenReturn(false);
        when(roleRepository.findByName(RoleName.PRODUCTION_OPERATOR)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(createRequest(Set.of(RoleName.PRODUCTION_OPERATOR))))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Unknown role");
    }

    @Test
    void createNormalizesFieldsAndPersistsUser() {
        when(userRepository.existsByUsernameIgnoreCase(anyString())).thenReturn(false);
        when(userRepository.existsByEmailIgnoreCase(anyString())).thenReturn(false);
        when(roleRepository.findByName(RoleName.PRODUCTION_OPERATOR)).thenReturn(Optional.of(operatorRole));
        when(passwordEncoder.encode("Str0ngPass")).thenReturn("hashed");

        UserDtos.UserResponse response = service.create(createRequest(Set.of(RoleName.PRODUCTION_OPERATOR)));

        assertThat(response.username()).isEqualTo("alice");
        assertThat(response.email()).isEqualTo("alice@example.com");
        assertThat(response.fullName()).isEqualTo("Alice Smith");
        assertThat(response.enabled()).isTrue();
        assertThat(response.roles()).extracting(UserDtos.RoleResponse::name)
                .containsExactly(RoleName.PRODUCTION_OPERATOR);
        verify(userRepository).save(any(User.class));
        verify(auditService).record(eq("USER_CREATE"), eq("User"), any(), anyString());
    }

    @Test
    void updateRejectsDuplicateEmailChange() {
        when(userRepository.findById(5L)).thenReturn(Optional.of(alice));
        when(userRepository.existsByEmailIgnoreCase("new@example.com")).thenReturn(true);
        UserDtos.UpdateUserRequest request = new UserDtos.UpdateUserRequest("new@example.com", "Alice",
                "Smith", null, Set.of(RoleName.PRODUCTION_OPERATOR), true, false);

        assertThatThrownBy(() -> service.update(5L, request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Email already exists");
    }

    @Test
    void updateAppliesFieldsAndFlags() {
        when(userRepository.findById(5L)).thenReturn(Optional.of(alice));
        when(roleRepository.findByName(RoleName.PRODUCTION_OPERATOR)).thenReturn(Optional.of(operatorRole));
        UserDtos.UpdateUserRequest request = new UserDtos.UpdateUserRequest("ALICE@example.com", "Alicia",
                "Smith-Jones", "555-0200", Set.of(RoleName.PRODUCTION_OPERATOR), false, true);

        UserDtos.UserResponse response = service.update(5L, request);

        assertThat(response.email()).isEqualTo("alice@example.com");
        assertThat(response.firstName()).isEqualTo("Alicia");
        assertThat(response.lastName()).isEqualTo("Smith-Jones");
        assertThat(response.enabled()).isFalse();
        assertThat(response.accountLocked()).isTrue();
        verify(userRepository).save(alice);
    }

    @Test
    void deleteRejectsOwnAccount() {
        authenticateAs("alice");
        when(userRepository.findById(5L)).thenReturn(Optional.of(alice));

        assertThatThrownBy(() -> service.delete(5L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("cannot delete your own account");
        verify(userRepository, never()).delete(any());
    }

    @Test
    void deleteRemovesAnotherUser() {
        authenticateAs("admin");
        when(userRepository.findById(5L)).thenReturn(Optional.of(alice));

        service.delete(5L);

        verify(userRepository).delete(alice);
    }

    @Test
    void resetPasswordStoresEncodedHash() {
        when(userRepository.findById(5L)).thenReturn(Optional.of(alice));
        when(passwordEncoder.encode("NewPass123")).thenReturn("new-hash");

        service.resetPassword(5L, new UserDtos.PasswordUpdateRequest("NewPass123"));

        assertThat(alice.getPasswordHash()).isEqualTo("new-hash");
        verify(userRepository).save(alice);
        verify(auditService).record(eq("PASSWORD_RESET"), eq("User"), eq("5"), anyString());
    }

    @Test
    void getMissingUserThrowsNotFound() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createRoleRejectsDuplicateName() {
        when(roleRepository.existsByName(RoleName.QUALITY_INSPECTOR)).thenReturn(true);

        assertThatThrownBy(() -> service.createRole(new UserDtos.RoleRequest(RoleName.QUALITY_INSPECTOR,
                "Inspector", Set.of(Permission.QUALITY_READ))))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Role already exists");
    }

    @Test
    void createRolePersistsPermissions() {
        when(roleRepository.existsByName(RoleName.QUALITY_INSPECTOR)).thenReturn(false);

        UserDtos.RoleResponse response = service.createRole(new UserDtos.RoleRequest(RoleName.QUALITY_INSPECTOR,
                "Inspector", Set.of(Permission.QUALITY_READ, Permission.QUALITY_WRITE)));

        assertThat(response.name()).isEqualTo(RoleName.QUALITY_INSPECTOR);
        assertThat(response.permissions()).containsExactlyInAnyOrder(Permission.QUALITY_READ, Permission.QUALITY_WRITE);
        verify(roleRepository).save(any(Role.class));
    }

    @Test
    void updateRoleRejectsRenameToExistingRole() {
        Role role = new Role();
        role.setId(2L);
        role.setName(RoleName.PRODUCTION_OPERATOR);
        role.setDescription("Operator");
        when(roleRepository.findById(2L)).thenReturn(Optional.of(role));
        when(roleRepository.existsByName(RoleName.PRODUCTION_MANAGER)).thenReturn(true);

        assertThatThrownBy(() -> service.updateRole(2L, new UserDtos.RoleRequest(RoleName.PRODUCTION_MANAGER,
                "Manager", Set.of(Permission.WORK_ORDER_WRITE))))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Role already exists");
    }

    @Test
    void deleteRoleRejectsAssignedRole() {
        Role role = new Role();
        role.setId(2L);
        role.setName(RoleName.PRODUCTION_OPERATOR);
        when(roleRepository.findById(2L)).thenReturn(Optional.of(role));
        when(userRepository.countByRoleId(2L)).thenReturn(3L);

        assertThatThrownBy(() -> service.deleteRole(2L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("assigned to users");
        verify(roleRepository, never()).delete(any());
    }

    @Test
    void deleteRoleRejectsAdministratorRole() {
        Role role = new Role();
        role.setId(1L);
        role.setName(RoleName.ADMIN);
        when(roleRepository.findById(1L)).thenReturn(Optional.of(role));
        when(userRepository.countByRoleId(1L)).thenReturn(0L);

        assertThatThrownBy(() -> service.deleteRole(1L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("administrator role is protected");
    }

    @Test
    void deleteRoleRemovesUnassignedRole() {
        Role role = new Role();
        role.setId(2L);
        role.setName(RoleName.PRODUCTION_OPERATOR);
        when(roleRepository.findById(2L)).thenReturn(Optional.of(role));
        when(userRepository.countByRoleId(2L)).thenReturn(0L);

        service.deleteRole(2L);

        verify(roleRepository).delete(role);
        verify(auditService).record(eq("ROLE_DELETE"), eq("Role"), eq("2"), anyString());
    }

    @Test
    void rolesListsAllRolesOrdered() {
        Role adminRole = new Role();
        adminRole.setId(1L);
        adminRole.setName(RoleName.ADMIN);
        adminRole.setDescription("Administrator");
        when(roleRepository.findAllByOrderByNameAsc()).thenReturn(List.of(adminRole, operatorRole));

        List<UserDtos.RoleResponse> roles = service.roles();

        assertThat(roles).extracting(UserDtos.RoleResponse::name)
                .containsExactly(RoleName.ADMIN, RoleName.PRODUCTION_OPERATOR);
    }
}
