package com.flexcrm.backend.security;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface PermissionRepository extends JpaRepository<Permission, UUID> {

    List<Permission> findAllByOrderByPermissionKeyAsc();

    List<Permission> findAllByPermissionKeyIn(Collection<String> permissionKeys);
}
