package com.logistics.controller;

import com.logistics.common.R;
import com.logistics.dto.VehicleDto;
import com.logistics.entity.TransportVehicle;
import com.logistics.entity.VehicleModel;
import com.logistics.service.VehicleSelectService;
import com.logistics.service.VehicleService;
import com.logistics.entity.TransportVehicle;
import com.logistics.mapper.TransportVehicleMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "车辆与智能推荐")
@RestController
@RequestMapping("/api/v1/vehicles")
@RequiredArgsConstructor
public class VehicleController {

    private final VehicleService vehicleService;
    private final VehicleSelectService vehicleSelectService;
    private final TransportVehicleMapper fleetMapper;

    @Operation(summary = "车型列表")
    @GetMapping
    public R<List<VehicleModel>> models() {
        return R.ok(vehicleService.listModels());
    }

    @Operation(summary = "车队实车列表")
    @GetMapping("/fleet")
    public R<List<TransportVehicle>> fleet(@RequestParam(required = false) String status) {
        return R.ok(fleetMapper.selectList(Wrappers.<TransportVehicle>lambdaQuery()
                .eq(status != null && !status.isBlank(), TransportVehicle::getStatus, status)
                .orderByAsc(TransportVehicle::getId)));
    }

    @Operation(summary = "车型详情")
    @GetMapping("/{key}")
    public R<VehicleModel> model(@PathVariable String key) {
        return R.ok(vehicleService.getModel(key));
    }

    @Operation(summary = "智能推荐车辆")
    @PostMapping("/recommend")
    public R<Map<String, Object>> recommend(@Valid @RequestBody VehicleDto.RecommendRequest req) {
        return R.ok(vehicleService.recommend(req));
    }

    @Operation(summary = "校验用户自主选择的车辆")
    @PostMapping("/select")
    public R<Map<String, Object>> select(@Valid @RequestBody VehicleDto.SelectRequest req) {
        return R.ok(vehicleSelectService.select(req), "车辆校验通过");
    }
}
