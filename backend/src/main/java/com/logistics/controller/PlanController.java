package com.logistics.controller;

import com.logistics.common.R;
import com.logistics.entity.TransportPlan;
import com.logistics.service.PlanService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "运输方案")
@RestController
@RequestMapping("/api/v1/transport-plans")
@RequiredArgsConstructor
public class PlanController {

    private final PlanService planService;

    @Operation(summary = "我的运输方案列表")
    @GetMapping
    public R<List<TransportPlan>> list() {
        return R.ok(planService.listMine());
    }

    @Operation(summary = "运输方案详情")
    @GetMapping("/{id}")
    public R<TransportPlan> detail(@PathVariable String id) {
        return R.ok(planService.get(id));
    }

    @Operation(summary = "创建运输方案")
    @PostMapping
    public R<TransportPlan> create(@RequestBody Map<String, Object> body) {
        return R.ok(planService.create(body), "方案已保存");
    }

    @Operation(summary = "修改运输方案")
    @PutMapping("/{id}")
    public R<TransportPlan> update(@PathVariable String id, @RequestBody Map<String, Object> body) {
        return R.ok(planService.update(id, body), "方案已更新");
    }

    @Operation(summary = "删除运输方案")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable String id) {
        planService.delete(id);
        return R.ok(null, "方案已删除");
    }

    @Operation(summary = "再次使用运输方案")
    @PostMapping("/{id}/use")
    public R<Map<String, Object>> use(@PathVariable String id) {
        return R.ok(planService.use(id));
    }
}
