package com.flexcrm.backend.platform;

import com.flexcrm.backend.platform.dto.CreatePlatformUserRequest;
import com.flexcrm.backend.platform.dto.PlatformUserResponse;
import com.flexcrm.backend.security.PlatformPrincipal;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/platform/users")
public class PlatformUserController {

    private static final Logger logger = LoggerFactory.getLogger(PlatformUserController.class);

    private final PlatformUserManagementService platformUserManagementService;

    public PlatformUserController(
            PlatformUserManagementService platformUserManagementService
    ) {
        this.platformUserManagementService = platformUserManagementService;
    }

    @GetMapping
    public List<PlatformUserResponse> list(
            @AuthenticationPrincipal PlatformPrincipal actor
    ) {
        return platformUserManagementService.listPlatformUsers(actor);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PlatformUserResponse create(
            @AuthenticationPrincipal PlatformPrincipal actor,
            @Valid @RequestBody CreatePlatformUserRequest request
    ) {
        PlatformUserResponse created =
                platformUserManagementService.createPlatformStaff(request, actor);
        logger.info("Platform account {} created by Platform account {}",
                created.id(), actor.userId());
        return created;
    }
}
