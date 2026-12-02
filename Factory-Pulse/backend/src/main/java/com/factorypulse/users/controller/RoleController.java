package com.factorypulse.users.controller;

import com.factorypulse.common.dto.ApiMessage;
import com.factorypulse.users.dto.UserDtos;
import com.factorypulse.users.service.UserService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/roles")
@Tag(name = "Role Management")
public class RoleController {

    private final UserService userService;

    public RoleController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('ROLE_READ')")
    public ResponseEntity<List<UserDtos.RoleResponse>> list() {
        return ResponseEntity.ok(userService.roles());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('ROLE_WRITE')")
    public ResponseEntity<UserDtos.RoleResponse> create(@Valid @RequestBody UserDtos.RoleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.createRole(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('ROLE_WRITE')")
    public ResponseEntity<UserDtos.RoleResponse> update(@PathVariable Long id,
                                                        @Valid @RequestBody UserDtos.RoleRequest request) {
        return ResponseEntity.ok(userService.updateRole(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('ROLE_WRITE')")
    public ResponseEntity<ApiMessage> delete(@PathVariable Long id) {
        userService.deleteRole(id);
        return ResponseEntity.ok(new ApiMessage("Role deleted"));
    }
}
