package com.flexcrm.backend.platform;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class PlatformOwnerBootstrapRunner implements ApplicationRunner {

    private static final Logger logger =
            LoggerFactory.getLogger(PlatformOwnerBootstrapRunner.class);

    private final PlatformOwnerBootstrapService bootstrapService;
    private final boolean enabled;
    private final String firstName;
    private final String lastName;
    private final String email;
    private final String password;

    public PlatformOwnerBootstrapRunner(
            PlatformOwnerBootstrapService bootstrapService,
            @Value("${flexcrm.platform.bootstrap.enabled:false}") boolean enabled,
            @Value("${flexcrm.platform.bootstrap.first-name:}") String firstName,
            @Value("${flexcrm.platform.bootstrap.last-name:}") String lastName,
            @Value("${flexcrm.platform.bootstrap.email:}") String email,
            @Value("${flexcrm.platform.bootstrap.password:}") String password
    ) {
        this.bootstrapService = bootstrapService;
        this.enabled = enabled;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (bootstrapService.createFirstOwnerIfNeeded(
                enabled,
                firstName,
                lastName,
                email,
                password
        )) {
            logger.info("Created the initial FlexCRM Platform Owner account.");
        }
    }
}
