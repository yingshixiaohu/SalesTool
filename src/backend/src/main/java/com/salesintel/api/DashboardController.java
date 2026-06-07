package com.salesintel.api;

import com.salesintel.model.Models.DashboardSummary;
import com.salesintel.security.AuthContext;
import com.salesintel.service.DashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {
  private final DashboardService dashboardService;

  public DashboardController(DashboardService dashboardService) {
    this.dashboardService = dashboardService;
  }

  @GetMapping("/summary")
  public ApiResponse<DashboardSummary> summary() {
    return ApiResponse.ok(dashboardService.summary(AuthContext.requireUser()));
  }
}
