package com.flexcrm.backend.user;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.List;
import java.util.UUID;

public interface TenantRoleRepository extends JpaRepository<TenantRole, UUID> {

    @EntityGraph(attributePaths = "permissions")
    Optional<TenantRole> findByTenant_IdAndRoleKey(UUID tenantId, String roleKey);

    @EntityGraph(attributePaths = "permissions")
    List<TenantRole> findAllByTenant_IdOrderByTitleAsc(UUID tenantId);

    List<TenantRole> findAllByTenant_Id(UUID tenantId);

    boolean existsByTenant_IdAndRoleKey(UUID tenantId, String roleKey);

    boolean existsByTenant_IdAndTitleIgnoreCase(UUID tenantId, String title);
}
