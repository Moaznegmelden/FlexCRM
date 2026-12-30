package com.flexcrm.backend.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    @EntityGraph(attributePaths = "roles")
    Optional<User> findWithRolesById(UUID id);

    @EntityGraph(attributePaths = {"tenantRoles", "tenantRoles.permissions"})
    Optional<User> findWithTenantRolesById(UUID id);

    Optional<User> findByTenantIdAndEmail(UUID tenantId, String email);

    @EntityGraph(attributePaths = {"roles", "tenant", "tenantRoles", "tenantRoles.permissions"})
    Optional<User> findByTenant_SlugAndEmail(String tenantSlug, String email);

    @EntityGraph(attributePaths = "tenantRoles")
    List<User> findAllByTenant_IdOrderByCreatedAtDesc(UUID tenantId);

    List<User> findAllByTenant_IdAndStatusOrderByFirstNameAscLastNameAsc(UUID tenantId, String status);

    Optional<User> findByIdAndTenant_IdAndStatus(UUID id, UUID tenantId, String status);

    boolean existsByTenantIdAndEmail(UUID tenantId, String email);
}
