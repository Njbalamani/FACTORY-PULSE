package com.factorypulse.users.repository;

import com.factorypulse.common.enums.RoleName;
import com.factorypulse.users.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {

    Optional<Role> findByName(RoleName name);

    boolean existsByName(RoleName name);

    List<Role> findAllByOrderByNameAsc();
}
