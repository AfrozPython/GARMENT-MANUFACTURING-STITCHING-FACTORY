package com.stitchnexus.erp.controller;

import com.stitchnexus.erp.service.*;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ops")
public class OperationsController {

    private final ProductionOrderService orderService;
    private final StitchingService stitchingService;
    private final SettingsService settingsService;
    private final AuthService authService;

    public OperationsController(ProductionOrderService orderService, StitchingService stitchingService,
                                SettingsService settingsService, AuthService authService) {
        this.orderService = orderService;
        this.stitchingService = stitchingService;
        this.settingsService = settingsService;
        this.authService = authService;
    }

    @PostMapping("/orders")
    public Map<String, String> createOrder(@RequestBody Map<String, String> body,
                                           @RequestHeader(value = "X-Auth-Token", required = false) String token) {
        var user = authService.resolveToken(token).orElse(null);
        return orderService.createOrderWithBatchesAndStages(body,
                user != null ? user.role() : "Production Manager",
                user != null ? user.username() : "local");
    }

    @PostMapping("/stitching")
    public Map<String, String> recordStitching(@RequestBody Map<String, String> body,
                                               @RequestHeader(value = "X-Auth-Token", required = false) String token) {
        var user = authService.resolveToken(token).orElse(null);
        return stitchingService.recordStitching(body,
                user != null ? user.role() : "Department Supervisor",
                user != null ? user.username() : "local");
    }

    @GetMapping("/stitching/employee-performance")
    public List<Map<String, Object>> employeePerformance() {
        return stitchingService.getEmployeePerformanceSummary();
    }

    @GetMapping("/excess-stitching/specs")
    public List<SettingsService.StitchingOpSpec> opSpecs() {
        return settingsService.getOperationSpecs();
    }

    @PostMapping("/excess-stitching/specs")
    public SettingsService.StitchingOpSpec addOpSpec(@RequestBody SettingsService.StitchingOpSpec spec) {
        return settingsService.addOperationSpec(spec);
    }

    @GetMapping("/excess-stitching/check")
    public Map<String, Object> checkExcessStitch(@RequestParam String productType,
                                                 @RequestParam String operationName,
                                                 @RequestParam int actualStitchCount) {
        return stitchingService.calculateExcessStitchCheck(productType, operationName, actualStitchCount);
    }

    @PostMapping("/fabric-consumption")
    public Map<String, String> recordFabricConsumption(@RequestBody Map<String, String> body,
                                                       @RequestHeader(value = "X-Auth-Token", required = false) String token) {
        var user = authService.resolveToken(token).orElse(null);
        return orderService.recordFabricConsumption(body,
                user != null ? user.role() : "Inventory Manager",
                user != null ? user.username() : "local");
    }

    @PostMapping("/quality-inspection")
    public Map<String, String> recordQuality(@RequestBody Map<String, String> body,
                                             @RequestHeader(value = "X-Auth-Token", required = false) String token) {
        var user = authService.resolveToken(token).orElse(null);
        return orderService.recordQualityInspection(body,
                user != null ? user.role() : "Quality Inspector",
                user != null ? user.username() : "local");
    }
}
