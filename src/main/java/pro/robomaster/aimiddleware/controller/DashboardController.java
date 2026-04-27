package pro.robomaster.aimiddleware.controller;

import pro.robomaster.aimiddleware.common.Result;
import pro.robomaster.aimiddleware.dto.DashboardOverview;
import pro.robomaster.aimiddleware.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Dashboard controller
 */
@Tag(name = "Dashboard", description = "Dashboard overview APIs")
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    @Autowired
    private DashboardService dashboardService;

    @Operation(summary = "Get dashboard overview data")
    @GetMapping("/overview")
    public Result<DashboardOverview> getOverview() {
        DashboardOverview overview = dashboardService.getOverview();
        return Result.success(overview);
    }
}