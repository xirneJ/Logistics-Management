package com.logistics.controller;

import com.logistics.common.R;
import com.logistics.entity.*;
import com.logistics.service.SupportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "仓储与客户服务")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class SupportController {

    private final SupportService supportService;

    @Operation(summary = "仓库列表")
    @GetMapping("/warehouses")
    public R<List<Warehouse>> warehouses() {
        return R.ok(supportService.warehouses());
    }

    @Operation(summary = "客户档案")
    @GetMapping("/customers")
    public R<List<Customer>> customers(@RequestParam(required = false) String keyword) {
        return R.ok(supportService.customers(keyword));
    }

    @Operation(summary = "货物字典")
    @GetMapping("/goods")
    public R<List<Goods>> goods() {
        return R.ok(supportService.goods());
    }

    @Operation(summary = "批次列表")
    @GetMapping("/batches")
    public R<List<Batch>> batches(@RequestParam(required = false) String warehouseId) {
        return R.ok(supportService.batches(warehouseId));
    }

    @Operation(summary = "库存列表")
    @GetMapping("/stocks")
    public R<List<Stock>> stocks(@RequestParam(required = false) String warehouseId,
                                 @RequestParam(required = false) String status) {
        return R.ok(supportService.stocks(warehouseId, status));
    }

    @Operation(summary = "库存调整")
    @PutMapping("/stocks/{id}/adjust")
    public R<Stock> adjustStock(@PathVariable String id, @RequestBody Map<String, Object> body) {
        int delta = body.get("delta") == null ? 0 : Integer.parseInt(String.valueOf(body.get("delta")));
        return R.ok(supportService.adjustStock(id, delta, String.valueOf(body.get("reason"))), "库存已调整");
    }

    @Operation(summary = "库位列表")
    @GetMapping("/slots")
    public R<List<Slot>> slots(@RequestParam(required = false) String warehouseId) {
        return R.ok(supportService.slots(warehouseId));
    }

    @Operation(summary = "出入库作业单")
    @GetMapping("/work-orders")
    public R<List<WorkOrder>> workOrders(@RequestParam(required = false) String type,
                                         @RequestParam(required = false) String status) {
        return R.ok(supportService.workOrders(type, status));
    }

    @Operation(summary = "推进作业状态")
    @PutMapping("/work-orders/{id}/advance")
    public R<WorkOrder> advance(@PathVariable String id) {
        return R.ok(supportService.advanceWork(id), "作业状态已推进");
    }

    @Operation(summary = "月台预约列表")
    @GetMapping("/docks")
    public R<List<DockAppointment>> docks() {
        return R.ok(supportService.docks());
    }

    @Operation(summary = "月台到车/完成装卸")
    @PutMapping("/docks/{id}/{action}")
    public R<DockAppointment> dockAction(@PathVariable String id, @PathVariable String action) {
        return R.ok(supportService.dockAction(id, action), "月台状态已更新");
    }

    @Operation(summary = "能耗设备")
    @GetMapping("/energy/devices")
    public R<List<EnergyDevice>> devices() {
        return R.ok(supportService.devices());
    }

    @Operation(summary = "切换设备状态")
    @PutMapping("/energy/devices/{id}/toggle")
    public R<EnergyDevice> toggleDevice(@PathVariable String id) {
        return R.ok(supportService.toggleDevice(id), "设备状态已切换");
    }

    @Operation(summary = "节能建议")
    @GetMapping("/energy/tips")
    public R<List<EnergyTip>> tips() {
        return R.ok(supportService.tips());
    }

    @Operation(summary = "标记节能建议已处理")
    @PutMapping("/energy/tips/{id}/done")
    public R<EnergyTip> tipDone(@PathVariable String id) {
        return R.ok(supportService.markTipDone(id), "已标记处理");
    }

    @Operation(summary = "预约提货列表")
    @GetMapping("/pickups")
    public R<List<PickupAppointment>> pickups() {
        return R.ok(supportService.pickups());
    }

    @Operation(summary = "新增预约提货")
    @PostMapping("/pickups")
    public R<PickupAppointment> createPickup(@RequestBody Map<String, Object> body) {
        return R.ok(supportService.createPickup(body), "预约已提交");
    }

    @Operation(summary = "更新预约状态")
    @PutMapping("/pickups/{id}/status")
    public R<PickupAppointment> pickupStatus(@PathVariable String id, @RequestParam String status) {
        return R.ok(supportService.pickupStatus(id, status), "预约状态已更新");
    }

    @Operation(summary = "电子回单")
    @GetMapping("/receipts")
    public R<List<Receipt>> receipts() {
        return R.ok(supportService.receipts());
    }

    @Operation(summary = "服务评价列表")
    @GetMapping("/ratings")
    public R<List<ServiceRating>> ratings() {
        return R.ok(supportService.ratings());
    }

    @Operation(summary = "提交服务评价")
    @PostMapping("/ratings")
    public R<ServiceRating> createRating(@RequestBody Map<String, Object> body) {
        return R.ok(supportService.createRating(body), "评价已提交");
    }

    @Operation(summary = "系统通知")
    @GetMapping("/notices")
    public R<List<SystemNotice>> notices() {
        return R.ok(supportService.notices());
    }

    @Operation(summary = "标记通知已读")
    @PutMapping("/notices/{id}/read")
    public R<Map<String, Object>> readNotice(@PathVariable String id) {
        return R.ok(supportService.readNotice(id));
    }
}
