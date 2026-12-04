package com.logistics.controller;

import com.logistics.common.R;
import com.logistics.entity.CourierInfo;
import com.logistics.entity.CourierTask;
import com.logistics.service.CourierService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "快递员与配送任务")
@RestController
@RequestMapping("/api/v1/couriers")
@RequiredArgsConstructor
public class CourierController {

    private final CourierService courierService;

    @Operation(summary = "快递员列表")
    @GetMapping
    public R<List<Map<String, Object>>> list(@RequestParam(required = false) String keyword,
                                             @RequestParam(required = false) String status) {
        return R.ok(courierService.list(keyword, status));
    }

    @Operation(summary = "快递员详情")
    @GetMapping("/{id}")
    public R<Map<String, Object>> detail(@PathVariable String id) {
        return R.ok(courierService.detail(id));
    }

    @Operation(summary = "快递员配送任务")
    @GetMapping("/{id}/tasks")
    public R<List<Map<String, Object>>> tasks(@PathVariable String id) {
        return R.ok(courierService.tasksOf(id));
    }

    @Operation(summary = "我的配送任务（快递员）")
    @GetMapping("/me/tasks")
    public R<List<Map<String, Object>>> myTasks() {
        return R.ok(courierService.myTasks());
    }

    @Operation(summary = "我的工作量统计（快递员）")
    @GetMapping("/me/stats")
    public R<Map<String, Object>> myStats() {
        return R.ok(courierService.myStats());
    }

    @Operation(summary = "更新配送任务状态")
    @PutMapping("/tasks/{taskId}/status")
    public R<Map<String, Object>> updateTask(@PathVariable String taskId,
                                             @RequestParam String status,
                                             @RequestParam(required = false) String remark) {
        return R.ok(courierService.updateTaskStatus(taskId, status, remark), "任务状态已更新");
    }

    @Operation(summary = "新增快递员（管理员）")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public R<CourierInfo> create(@RequestBody Map<String, Object> body) {
        return R.ok(courierService.create(body), "快递员已创建");
    }

    @Operation(summary = "修改快递员（管理员）")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public R<CourierInfo> update(@PathVariable String id, @RequestBody Map<String, Object> body) {
        return R.ok(courierService.update(id, body), "已更新");
    }

    @Operation(summary = "删除快递员（管理员）")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable String id) {
        courierService.delete(id);
        return R.ok(null, "已删除");
    }

    @Operation(summary = "创建配送任务")
    @PostMapping("/tasks")
    public R<CourierTask> createTask(@RequestBody Map<String, Object> body) {
        String orderId = String.valueOf(body.get("orderId"));
        String courierId = body.get("courierId") == null ? null : String.valueOf(body.get("courierId"));
        String vehicleId = body.get("vehicleId") == null ? null : String.valueOf(body.get("vehicleId"));
        String routeId = body.get("routeId") == null ? null : String.valueOf(body.get("routeId"));
        return R.ok(courierService.createTask(orderId, courierId, vehicleId, routeId), "配送任务已创建");
    }
}
