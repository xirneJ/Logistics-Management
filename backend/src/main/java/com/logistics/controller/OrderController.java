package com.logistics.controller;

import com.logistics.common.OrderStatus;
import com.logistics.common.PageResult;
import com.logistics.common.R;
import com.logistics.dto.OrderDto;
import com.logistics.entity.LogisticsOrder;
import com.logistics.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;

@Tag(name = "物流订单")
@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @Operation(summary = "订单分页列表")
    @GetMapping
    public R<PageResult<LogisticsOrder>> page(@RequestParam(defaultValue = "1") int page,
                                              @RequestParam(defaultValue = "10") int size,
                                              @RequestParam(required = false) String status,
                                              @RequestParam(required = false) String keyword,
                                              @RequestParam(required = false) String warehouseId,
                                              @RequestParam(required = false) String startDate,
                                              @RequestParam(required = false) String endDate,
                                              @RequestParam(required = false) String customerId,
                                              @RequestParam(required = false) String category,
                                              @RequestParam(required = false) String urgency) {
        return R.ok(orderService.page(page, Math.min(size, 100), status, keyword, warehouseId,
                startDate, endDate, customerId, category, urgency));
    }

    @Operation(summary = "订单详情")
    @GetMapping("/{id}")
    public R<LogisticsOrder> detail(@PathVariable String id) {
        return R.ok(orderService.detail(id));
    }

    @Operation(summary = "创建订单")
    @PostMapping
    public R<LogisticsOrder> create(@Valid @RequestBody OrderDto.CreateRequest req) {
        return R.ok(orderService.create(req), "下单成功");
    }

    @Operation(summary = "修改订单")
    @PutMapping("/{id}")
    public R<LogisticsOrder> update(@PathVariable String id, @RequestBody OrderDto.UpdateRequest req) {
        return R.ok(orderService.update(id, req), "订单已更新");
    }

    @Operation(summary = "取消订单")
    @DeleteMapping("/{id}")
    public R<Void> cancel(@PathVariable String id, @RequestParam(required = false) String reason) {
        orderService.cancel(id, reason);
        return R.ok(null, "订单已取消");
    }

    @Operation(summary = "推进订单状态")
    @PutMapping("/{id}/status")
    public R<LogisticsOrder> changeStatus(@PathVariable String id, @Valid @RequestBody OrderDto.StatusRequest req) {
        return R.ok(orderService.changeStatus(id, req.getStatus(), req.getRemark()), "状态已更新");
    }

    @Operation(summary = "按快递单号查询订单")
    @GetMapping("/tracking/{trackingNo}")
    public R<LogisticsOrder> byTrackingNo(@PathVariable String trackingNo) {
        return R.ok(orderService.detailByTrackingNo(trackingNo));
    }

    @Operation(summary = "订单可用状态与流转规则")
    @GetMapping("/status-options")
    public R<List<String>> statusOptions() {
        return R.ok(OrderStatus.ALL);
    }

    @Operation(summary = "审核通过")
    @PreAuthorize("hasAnyRole('ADMIN','USER')")
    @PostMapping("/{id}/approve")
    public R<LogisticsOrder> approve(@PathVariable String id) {
        return R.ok(orderService.changeStatus(id, OrderStatus.AUDITED, "仓库审核通过"), "审核通过");
    }
}
