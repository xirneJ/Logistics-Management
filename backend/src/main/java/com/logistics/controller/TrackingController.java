package com.logistics.controller;

import com.logistics.common.R;
import com.logistics.service.TrackingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "物流追踪")
@RestController
@RequestMapping("/api/v1/tracking")
@RequiredArgsConstructor
public class TrackingController {

    private final TrackingService trackingService;

    @Operation(summary = "按快递单号查询物流详情")
    @GetMapping("/{trackingNo}")
    public R<Map<String, Object>> tracking(@PathVariable String trackingNo) {
        return R.ok(trackingService.trackingByCode(trackingNo));
    }

    @Operation(summary = "查询物流时间轴")
    @GetMapping("/{trackingNo}/timeline")
    public R<List<Map<String, Object>>> timeline(@PathVariable String trackingNo) {
        return R.ok(trackingService.timeline(trackingNo));
    }

    @Operation(summary = "查询当前物流位置（模拟坐标）")
    @GetMapping("/{trackingNo}/location")
    public R<Map<String, Object>> location(@PathVariable String trackingNo) {
        return R.ok(trackingService.location(trackingNo));
    }
}
