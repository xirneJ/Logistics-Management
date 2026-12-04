package com.logistics.controller;

import com.logistics.common.R;
import com.logistics.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "数据驾驶舱")
@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @Operation(summary = "驾驶舱总览指标")
    @GetMapping("/overview")
    public R<Map<String, Object>> overview() {
        return R.ok(dashboardService.overview());
    }

    @Operation(summary = "KPI 卡片")
    @GetMapping("/kpis")
    public R<Map<String, Object>> kpis() {
        return R.ok(dashboardService.kpis());
    }

    @Operation(summary = "趋势数据")
    @GetMapping("/trends")
    public R<Map<String, Object>> trends(@RequestParam(defaultValue = "7") int days) {
        return R.ok(dashboardService.trends(days));
    }

    @Operation(summary = "分布数据")
    @GetMapping("/distribution")
    public R<Map<String, Object>> distribution() {
        return R.ok(dashboardService.distribution());
    }
}
