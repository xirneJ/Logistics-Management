package com.logistics.controller;

import com.logistics.common.R;
import com.logistics.service.ExceptionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "物流异常")
@RestController
@RequestMapping("/api/v1/exceptions")
@RequiredArgsConstructor
public class ExceptionController {

    private final ExceptionService exceptionService;

    @Operation(summary = "异常列表（支持多类型过滤，高风险优先）")
    @GetMapping
    public R<List<Map<String, Object>>> list(@RequestParam(required = false) String types,
                                             @RequestParam(required = false) String status,
                                             @RequestParam(required = false) String level,
                                             @RequestParam(required = false) String keyword) {
        return R.ok(exceptionService.list(types, status, level, keyword));
    }

    @Operation(summary = "异常详情（含处理记录）")
    @GetMapping("/{id}")
    public R<Map<String, Object>> detail(@PathVariable String id) {
        return R.ok(exceptionService.detail(id));
    }

    @Operation(summary = "创建异常")
    @PostMapping
    public R<Map<String, Object>> create(@RequestBody Map<String, Object> body) {
        return R.ok(exceptionService.create(body), "异常已记录");
    }

    @Operation(summary = "处理异常（assign/start/finish/reopen）")
    @PutMapping("/{id}/handle")
    public R<Map<String, Object>> handle(@PathVariable String id, @RequestBody Map<String, Object> body) {
        String action = body.get("action") == null ? "start" : String.valueOf(body.get("action"));
        String owner = body.get("owner") == null ? null : String.valueOf(body.get("owner"));
        String result = body.get("result") == null ? null : String.valueOf(body.get("result"));
        String suggestion = body.get("suggestion") == null ? null : String.valueOf(body.get("suggestion"));
        return R.ok(exceptionService.handle(id, action, owner, result, suggestion), "处理已提交");
    }

    @Operation(summary = "异常统计")
    @GetMapping("/stats")
    public R<Map<String, Object>> stats() {
        return R.ok(exceptionService.stats());
    }
}
