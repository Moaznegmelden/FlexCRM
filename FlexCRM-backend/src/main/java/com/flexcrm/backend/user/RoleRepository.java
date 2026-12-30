package com.flexcrm.backend.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RoleRepository extends JpaRepository<Role, UUID> {

    Optional<Role> findByName(String name);

    @EntityGraph(attributePaths = "permissions")
    @Query("select role from Role role order by role.name")
    List<Role> findAllWithPermissions();
}
