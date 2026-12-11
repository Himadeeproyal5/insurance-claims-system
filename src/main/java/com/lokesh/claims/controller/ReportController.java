package com.lokesh.claims.controller;

import com.lokesh.claims.service.ReportService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** Read-only analytics endpoints backed by hand-written SQL. */
@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/summary")
    public Map<String, Object> summary() {
        return reportService.summary();
    }

    @GetMapping("/claims-by-status")
    public List<Map<String, Object>> claimsByStatus() {
        return reportService.claimsByStatus();
    }

    @GetMapping("/loss-ratio")
    public List<Map<String, Object>> lossRatio() {
        return reportService.lossRatioByPolicyType();
    }

    @GetMapping("/top-claimants")
    public List<Map<String, Object>> topClaimants() {
        return reportService.topClaimants();
    }

    @GetMapping("/monthly-trend")
    public List<Map<String, Object>> monthlyTrend() {
        return reportService.monthlyTrend();
    }

    @GetMapping("/cover-utilisation")
    public List<Map<String, Object>> coverUtilisation() {
        return reportService.coverUtilisation();
    }
}
