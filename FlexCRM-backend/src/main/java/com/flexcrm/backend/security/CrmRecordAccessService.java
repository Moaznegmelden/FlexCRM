package com.flexcrm.backend.security;

import com.flexcrm.backend.user.User;
import com.flexcrm.backend.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

/** Applies the module permission plus per-record owner scope used by the core CRM modules. */
@Service
public class CrmRecordAccessService {
    private final UserRepository userRepository;

    public CrmRecordAccessService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public boolean canViewAll(FlexCrmPrincipal principal, String module) {
        return principal.permissions().contains(module + ".view_all");
    }

    public void requireModuleRead(FlexCrmPrincipal principal, String module) {
        requireModulePermission(principal, module, "read");
    }

    public UUID ownerFilter(FlexCrmPrincipal principal, String module) {
        return canViewAll(principal, module) ? null : principal.userId();
    }

    public void requireCreate(FlexCrmPrincipal principal, String module) {
        requireModulePermission(principal, module, "create");
    }

    public void requireReadable(FlexCrmPrincipal principal, String module, UUID ownerId) {
        requireModulePermission(principal, module, "read");
        if (!canRead(principal, module, ownerId)) {
            throw notFound(module);
        }
    }

    public boolean canRead(FlexCrmPrincipal principal, String module, UUID ownerId) {
        return principal.permissions().contains(module + ".read")
                && (principal.userId().equals(ownerId) || canViewAll(principal, module));
    }

    public void requireWritable(FlexCrmPrincipal principal, String module, UUID ownerId) {
        requireModulePermission(principal, module, "update");
        if (!principal.userId().equals(ownerId)
                && !principal.permissions().contains(module + ".update_all")) {
            throw notFound(module);
        }
    }

    public void requireDeletable(FlexCrmPrincipal principal, String module, UUID ownerId) {
        requireModulePermission(principal, module, "delete");
        if (!principal.userId().equals(ownerId)
                && !principal.permissions().contains(module + ".delete_all")) {
            throw notFound(module);
        }
    }

    public User ownerForCreate(FlexCrmPrincipal principal, String module, UUID requestedOwnerId) {
        if (requestedOwnerId == null || requestedOwnerId.equals(principal.userId())) {
            return userRepository.getReferenceById(principal.userId());
        }
        requireAssignment(principal, module);
        return findActiveUser(principal.tenantId(), requestedOwnerId);
    }

    /** Use an existing record's owner as the default for related records (for example, a Deal from a Contact). */
    public User ownerForCreate(FlexCrmPrincipal principal, String module, UUID requestedOwnerId,
                               UUID inheritedOwnerId) {
        if (requestedOwnerId != null) return ownerForCreate(principal, module, requestedOwnerId);
        if (inheritedOwnerId == null) return userRepository.getReferenceById(principal.userId());
        return findActiveUser(principal.tenantId(), inheritedOwnerId);
    }

    public User ownerForUpdate(FlexCrmPrincipal principal, String module,
                              UUID currentOwnerId, UUID requestedOwnerId) {
        if (requestedOwnerId == null || requestedOwnerId.equals(currentOwnerId)) {
            return userRepository.getReferenceById(currentOwnerId);
        }
        requireAssignment(principal, module);
        return findActiveUser(principal.tenantId(), requestedOwnerId);
    }

    private User findActiveUser(UUID tenantId, UUID userId) {
        return userRepository.findByIdAndTenant_IdAndStatus(userId, tenantId, "ACTIVE")
                .orElseThrow(() -> new IllegalArgumentException("Choose an active employee from this workspace."));
    }

    private void requireAssignment(FlexCrmPrincipal principal, String module) {
        if (!principal.permissions().contains(module + ".assign")) {
            throw new AccessDeniedException("Your role cannot assign this record to another employee.");
        }
    }

    private void requireModulePermission(FlexCrmPrincipal principal, String module, String action) {
        if (!principal.permissions().contains(module + "." + action)) {
            throw new AccessDeniedException("Your role cannot " + action + " " + module + ".");
        }
    }

    private ResponseStatusException notFound(String module) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND,
                "The " + module + " record was not found in this workspace.");
    }
}
