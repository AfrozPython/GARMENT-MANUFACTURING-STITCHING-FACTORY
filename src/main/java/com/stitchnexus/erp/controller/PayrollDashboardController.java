package com.stitchnexus.erp.controller;

import com.stitchnexus.erp.service.*;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class PayrollDashboardController {

    private final PayrollFinanceService payrollService;
    private final DashboardAiService dashboardAiService;
    private final SettingsService settingsService;
    private final AuditLogService auditLogService;
    private final AuthService authService;

    public PayrollDashboardController(PayrollFinanceService payrollService, DashboardAiService dashboardAiService,
                                      SettingsService settingsService, AuditLogService auditLogService, AuthService authService) {
        this.payrollService = payrollService;
        this.dashboardAiService = dashboardAiService;
        this.settingsService = settingsService;
        this.auditLogService = auditLogService;
        this.authService = authService;
    }

    @PostMapping("/payroll/calculate")
    public Map<String, Object> calculateSalary(@RequestBody Map<String, Object> req,
                                               @RequestParam(defaultValue = "false") boolean save,
                                               @RequestHeader(value = "X-Auth-Token", required = false) String token) {
        var user = authService.resolveToken(token).orElse(null);
        return payrollService.calculateEmployeeSalary(req, save,
                user != null ? user.role() : "HR Manager",
                user != null ? user.username() : "local");
    }

    @GetMapping("/finance/summary")
    public Map<String, Object> financeSummary() {
        return payrollService.getFinancialSummary();
    }

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard() {
        return dashboardAiService.buildDashboardData();
    }

    @GetMapping("/ai/insights")
    public Map<String, Object> aiInsights() {
        return dashboardAiService.generateAiInsights();
    }

    @GetMapping("/settings")
    public Map<String, Object> getSettings() {
        return settingsService.getConfig();
    }

    @PostMapping("/settings")
    public Map<String, Object> updateSettings(@RequestBody Map<String, Object> body,
                                              @RequestHeader(value = "X-Auth-Token", required = false) String token) {
        var user = authService.resolveToken(token).orElse(null);
        auditLogService.log(user != null ? user.role() : "Super Administrator",
                user != null ? user.username() : "local", "SETTINGS", "UPDATE", "CONFIG", "Updated factory configuration");
        return settingsService.updateConfig(body);
    }

    @GetMapping("/audit-logs")
    public List<Map<String, String>> auditLogs() {
        return auditLogService.listLogs();
    }
}
