package com.logistics.controller;

import com.logistics.common.R;
import com.logistics.entity.LogisticsNode;
import com.logistics.entity.TransportRoute;
import com.logistics.service.NodeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "物流节点与地图")
@RestController
@RequestMapping("/api/v1/logistics")
@RequiredArgsConstructor
public class NodeController {

    private final NodeService nodeService;

    @Operation(summary = "物流节点列表")
    @GetMapping("/nodes")
    public R<List<LogisticsNode>> nodes(@RequestParam(required = false) String type,
                                        @RequestParam(required = false) String status,
                                        @RequestParam(required = false) String city) {
        return R.ok(nodeService.list(type, status, city));
    }

    @Operation(summary = "物流节点详情")
    @GetMapping("/nodes/{id}")
    public R<LogisticsNode> node(@PathVariable String id) {
        return R.ok(nodeService.detail(id));
    }

    @Operation(summary = "新增节点（管理员）")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/nodes")
    public R<LogisticsNode> create(@RequestBody Map<String, Object> body) {
        return R.ok(nodeService.create(body), "节点已创建");
    }

    @Operation(summary = "修改节点（管理员）")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/nodes/{id}")
    public R<LogisticsNode> update(@PathVariable String id, @RequestBody Map<String, Object> body) {
        return R.ok(nodeService.update(id, body), "节点已更新");
    }

    @Operation(summary = "删除节点（管理员）")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/nodes/{id}")
    public R<Void> delete(@PathVariable String id) {
        nodeService.delete(id);
        return R.ok(null, "节点已删除");
    }

    @Operation(summary = "运输线路列表")
    @GetMapping("/routes")
    public R<List<TransportRoute>> routes(@RequestParam(required = false) String fromCity,
                                          @RequestParam(required = false) String toCity) {
        return R.ok(nodeService.routes(fromCity, toCity));
    }

    @Operation(summary = "车辆/快递员位置（模拟坐标）")
    @GetMapping("/vehicles")
    public R<List<Map<String, Object>>> vehicles() {
        return R.ok(nodeService.vehiclePositions());
    }

    @Operation(summary = "节点负载统计")
    @GetMapping("/nodes/load-stats")
    public R<Map<String, Object>> loadStats() {
        return R.ok(nodeService.loadStats());
    }
}
