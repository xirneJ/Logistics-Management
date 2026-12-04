package com.logistics.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.logistics.common.R;
import com.logistics.entity.SysUser;
import com.logistics.mapper.SysRoleMapper;
import com.logistics.mapper.SysUserMapper;
import com.logistics.service.SimulatorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@Tag(name = "平台管理")
@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SimulatorService simulatorService;
    private final JdbcTemplate jdbc;

    @Operation(summary = "用户列表")
    @GetMapping("/users")
    public R<List<Map<String, Object>>> users() {
        List<SysUser> users = userMapper.selectList(Wrappers.<SysUser>lambdaQuery().orderByAsc(SysUser::getId));
        List<Map<String, Object>> list = new ArrayList<>();
        for (SysUser u : users) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", u.getId());
            m.put("username", u.getUsername());
            m.put("realName", u.getRealName());
            m.put("phone", u.getPhone());
            m.put("dept", u.getDept());
            m.put("status", u.getStatus() != null && u.getStatus() == 1 ? "启用" : "停用");
            m.put("lastLoginAt", u.getLastLoginAt());
            m.put("roles", roleMapper.selectRoleCodesByUserId(u.getId()));
            m.put("createdAt", u.getCreatedAt());
            list.add(m);
        }
        return R.ok(list);
    }

    @Operation(summary = "启用/停用用户")
    @PutMapping("/users/{id}/status")
    public R<Void> toggleUser(@PathVariable Long id, @RequestParam int status) {
        SysUser u = userMapper.selectById(id);
        if (u == null) {
            return R.fail(404, "用户不存在");
        }
        u.setStatus(status);
        userMapper.updateById(u);
        return R.ok(null, status == 1 ? "已启用" : "已停用");
    }

    @Operation(summary = "操作日志")
    @GetMapping("/logs")
    public R<List<Map<String, Object>>> logs(@RequestParam(defaultValue = "100") int limit) {
        return R.ok(jdbc.queryForList("SELECT * FROM operation_log ORDER BY id DESC LIMIT ?", Math.min(limit, 500)));
    }

    @Operation(summary = "模拟调度状态")
    @GetMapping("/simulate/status")
    public R<Map<String, Object>> simStatus() {
        return R.ok(simulatorService.status());
    }

    @Operation(summary = "手动推进一次模拟调度")
    @PostMapping("/simulate/step")
    public R<Map<String, Object>> simStep() {
        return R.ok(simulatorService.step(), "模拟调度已执行");
    }

    @Operation(summary = "启停模拟调度")
    @PostMapping("/simulate/toggle")
    public R<Void> simToggle(@RequestParam boolean running) {
        simulatorService.setRunning(running);
        return R.ok(null, running ? "模拟调度已启用" : "模拟调度已暂停");
    }

    @Operation(summary = "系统参数列表")
    @GetMapping("/configs")
    public R<List<Map<String, Object>>> configs() {
        return R.ok(jdbc.queryForList("SELECT config_key, config_value, remark FROM system_config ORDER BY config_key"));
    }

    @Operation(summary = "更新系统参数")
    @PutMapping("/configs/{key}")
    public R<Void> updateConfig(@PathVariable String key, @RequestParam String value) {
        int n = jdbc.update("UPDATE system_config SET config_value = ? WHERE config_key = ?", value, key);
        return n > 0 ? R.ok(null, "参数已更新") : R.fail(404, "参数不存在");
    }
}
