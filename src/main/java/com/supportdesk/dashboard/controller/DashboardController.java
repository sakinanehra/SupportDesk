package com.supportdesk.dashboard.controller;

import com.supportdesk.common.api.ApiResponse;
import com.supportdesk.dashboard.dto.DashboardSummaryResponse;
import com.supportdesk.dashboard.service.DashboardService;
import com.supportdesk.history.dto.ActivityResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/summary")
    public ApiResponse<DashboardSummaryResponse> summary() {
        return ApiResponse.ok(dashboardService.summary());
    }

    @GetMapping("/recent-activity")
    public ApiResponse<List<ActivityResponse>> recentActivity(@RequestParam(defaultValue = "10") int limit) {
        return ApiResponse.ok(dashboardService.recentActivity(limit));
    }
}
