package com.flexcrm.backend.platform;

import com.flexcrm.backend.security.PlatformPrincipal;
import com.flexcrm.backend.user.User;
import com.flexcrm.backend.user.UserService;
import com.flexcrm.backend.user.dto.RegisterUserRequest;
import com.flexcrm.backend.user.dto.RegisterUserResponse;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/platform/tenants/{tenantId}/users")
public class PlatformTenantUserController {

    private static final Logger logger = LoggerFactory.getLogger(PlatformTenantUserController.class);

    private final UserService userService;

    public PlatformTenantUserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RegisterUserResponse createForTenant(
            @PathVariable UUID tenantId,
            @AuthenticationPrincipal PlatformPrincipal actor,
            @Valid @RequestBody RegisterUserRequest request
    ) {
        User user = userService.registerUser(
                tenantId,
                request.firstName(),
                request.lastName(),
                request.email(),
                request.password(),
                request.roleKey()
        );
        logger.info("Tenant user {} created for tenant {} by Platform account {}",
                user.getId(), tenantId, actor.userId());
        return RegisterUserResponse.from(user);
    }
}
