package com.flexcrm.backend;

import com.flexcrm.backend.security.SpaCsrfTokenRequestHandler;
import com.flexcrm.backend.security.TenantLoginAuthenticationProvider;
import com.flexcrm.backend.security.PlatformLoginAuthenticationProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.authentication.session.CompositeSessionAuthenticationStrategy;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfAuthenticationStrategy;
import org.springframework.security.web.context.DelegatingSecurityContextRepository;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.RequestAttributeSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpMethod;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.beans.factory.annotation.Value;

import java.util.List;

@Configuration
public class SecurityConfig {

    @Bean
    public AuthenticationManager authenticationManager(
            TenantLoginAuthenticationProvider tenantProvider,
            PlatformLoginAuthenticationProvider platformProvider
    ) {
        return new ProviderManager(List.of(tenantProvider, platformProvider));
    }

    @Bean
    public CookieCsrfTokenRepository csrfTokenRepository(
            @Value("${server.servlet.session.cookie.secure:false}")
            boolean secureCookie
    ) {
        CookieCsrfTokenRepository repository =
                CookieCsrfTokenRepository.withHttpOnlyFalse();

        repository.setCookieCustomizer(cookie -> cookie
                .secure(secureCookie)
                .sameSite("Lax")
        );

        return repository;
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new DelegatingSecurityContextRepository(
                new RequestAttributeSecurityContextRepository(),
                new HttpSessionSecurityContextRepository()
        );
    }

    @Bean
    public SessionAuthenticationStrategy sessionAuthenticationStrategy(
            CookieCsrfTokenRepository csrfTokenRepository
    ) {
        return new CompositeSessionAuthenticationStrategy(List.of(
                new ChangeSessionIdAuthenticationStrategy(),
                new CsrfAuthenticationStrategy(csrfTokenRepository)
        ));
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            CookieCsrfTokenRepository csrfTokenRepository,
            SecurityContextRepository securityContextRepository
    ) throws Exception {
        http
                .csrf(csrf -> csrf
                        .csrfTokenRepository(csrfTokenRepository)
                        .csrfTokenRequestHandler(
                                new SpaCsrfTokenRequestHandler()
                        )
                )
                .securityContext(context -> context
                        .securityContextRepository(securityContextRepository)
                )
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(
                                new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)
                        )
                )
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                )
                .logout(logout -> logout
                        .logoutUrl("/api/auth/logout")
                        .logoutSuccessHandler((request, response, authentication) ->
                                response.setStatus(HttpStatus.NO_CONTENT.value())
                        )
                )
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/api/health").permitAll()
                        .requestMatchers("/api/onboarding")
                        .hasAuthority("platform.companies.manage")
                        .requestMatchers(HttpMethod.POST, "/api/tenants")
                        .hasAuthority("platform.companies.manage")
                        .requestMatchers(HttpMethod.POST, "/api/users/register")
                        .hasAuthority("organization.users.manage")
                        .requestMatchers(HttpMethod.GET, "/api/users")
                        .hasAuthority("organization.users.read")
                        .requestMatchers(HttpMethod.GET, "/api/tenant/roles", "/api/tenant/permissions")
                        .hasAuthority("organization.permissions.read")
                        .requestMatchers(HttpMethod.POST, "/api/tenant/roles")
                        .hasAuthority("organization.permissions.manage")
                        .requestMatchers(HttpMethod.PUT, "/api/tenant/roles/*")
                        .hasAuthority("organization.permissions.manage")
                        .requestMatchers("/api/platform/users", "/api/platform/users/**")
                        .hasAuthority("platform.users.manage")
                        .requestMatchers(HttpMethod.GET, "/api/platform/tenants")
                        .hasAnyAuthority("platform.companies.manage", "platform.tenant-users.manage")
                        .requestMatchers(HttpMethod.GET, "/api/platform/tenants/*/roles")
                        .hasAuthority("platform.tenant-users.manage")
                        .requestMatchers(HttpMethod.PUT, "/api/platform/tenants/*/status")
                        .hasAuthority("platform.companies.manage")
                        .requestMatchers(HttpMethod.POST, "/api/platform/tenants/*/users")
                        .hasAuthority("platform.tenant-users.manage")
                        .requestMatchers("/api/auth/csrf").permitAll()
                        .requestMatchers("/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/dashboard/overview")
                        .hasAuthority("dashboard.read")
                        .requestMatchers(HttpMethod.GET, "/api/leads")
                        .hasAuthority("leads.read")
                        .requestMatchers(HttpMethod.GET, "/api/leads/*/history")
                        .hasAuthority("leads.read")
                        .requestMatchers(HttpMethod.GET, "/api/leads/work-cycles/**")
                        .hasAuthority("leads.read")
                        .requestMatchers(HttpMethod.POST, "/api/leads")
                        .hasAuthority("leads.create")
                        .requestMatchers(HttpMethod.POST, "/api/leads/import")
                        .hasAuthority("data.import-export")
                        .requestMatchers(HttpMethod.POST, "/api/leads/work-cycles/*/activities")
                        .hasAnyAuthority("activities.calls.create", "activities.notes.create", "tasks.create")
                        .requestMatchers(HttpMethod.POST, "/api/leads/work-cycles/*/disqualify")
                        .hasAuthority("leads.update")
                        .requestMatchers(HttpMethod.GET, "/api/campaigns")
                        .hasAuthority("campaigns.read")
                        .requestMatchers(HttpMethod.POST, "/api/campaigns")
                        .hasAuthority("campaigns.manage")
                        .requestMatchers(HttpMethod.PUT, "/api/campaigns/*")
                        .hasAuthority("campaigns.manage")
                        .requestMatchers(HttpMethod.GET, "/api/crm/companies")
                        .hasAuthority("companies.read")
                        .requestMatchers(HttpMethod.POST, "/api/crm/companies")
                        .hasAuthority("companies.create")
                        .requestMatchers(HttpMethod.PUT, "/api/crm/companies/*")
                        .hasAuthority("companies.update")
                        .requestMatchers(HttpMethod.DELETE, "/api/crm/companies/*")
                        .hasAuthority("companies.delete")
                        .requestMatchers(HttpMethod.GET, "/api/crm/contacts")
                        .hasAuthority("contacts.read")
                        .requestMatchers(HttpMethod.POST, "/api/crm/contacts")
                        .hasAuthority("contacts.create")
                        .requestMatchers(HttpMethod.PUT, "/api/crm/contacts/*")
                        .hasAuthority("contacts.update")
                        .requestMatchers(HttpMethod.DELETE, "/api/crm/contacts/*")
                        .hasAuthority("contacts.delete")
                        .requestMatchers(HttpMethod.GET, "/api/crm/tasks/assignees")
                        .hasAnyAuthority("tasks.read", "tasks.create")
                        .requestMatchers(HttpMethod.GET, "/api/crm/tasks/related/*/*")
                        .hasAuthority("tasks.read")
                        .requestMatchers(HttpMethod.GET, "/api/crm/tasks", "/api/crm/tasks/my-upcoming")
                        .hasAuthority("tasks.read")
                        .requestMatchers(HttpMethod.POST, "/api/crm/tasks")
                        .hasAuthority("tasks.create")
                        .requestMatchers(HttpMethod.PUT, "/api/crm/tasks/*", "/api/crm/tasks/*/status")
                        .hasAuthority("tasks.update")
                        .requestMatchers(HttpMethod.DELETE, "/api/crm/tasks/*")
                        .hasAuthority("tasks.delete")
                        .anyRequest().authenticated()
                );

        return http.build();
    }
}
