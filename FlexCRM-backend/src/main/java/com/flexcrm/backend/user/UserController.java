package com.flexcrm.backend.user;

import com.flexcrm.backend.security.FlexCrmPrincipal;
import com.flexcrm.backend.user.dto.RegisterUserRequest;
import com.flexcrm.backend.user.dto.RegisterUserResponse;
import com.flexcrm.backend.user.dto.TenantUserSummaryResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public List<TenantUserSummaryResponse> listUsers(
            @AuthenticationPrincipal FlexCrmPrincipal principal
    ) {
        if (principal == null || !"TENANT".equals(principal.accountType())) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Only a company employee can view workspace users."
            );
        }
        return userService.listUsersForTenant(principal.tenantId()).stream()
                .map(TenantUserSummaryResponse::from)
                .toList();
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public RegisterUserResponse registerUser(
            @AuthenticationPrincipal FlexCrmPrincipal principal,
            @Valid @RequestBody RegisterUserRequest request
    ) {
        if (principal == null || !"TENANT".equals(principal.accountType())) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Only a company administrator can create workspace users."
            );
        }

        User user = userService.registerUser(
                principal.tenantId(),
                request.firstName(),
                request.lastName(),
                request.email(),
                request.password(),
                request.roleKey()
        );

        return RegisterUserResponse.from(user);
    }
}
