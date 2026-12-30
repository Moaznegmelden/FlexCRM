package com.flexcrm.backend.dashboard;

import com.flexcrm.backend.security.FlexCrmPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardOverviewController {

    private final DashboardOverviewService dashboardOverviewService;

    public DashboardOverviewController(
            DashboardOverviewService dashboardOverviewService
    ) {
        this.dashboardOverviewService = dashboardOverviewService;
    }

    @GetMapping("/overview")
    public DashboardOverviewResponse getOverview(
            @AuthenticationPrincipal FlexCrmPrincipal principal
    ) {
        return dashboardOverviewService.getFor(principal);
    }
}
