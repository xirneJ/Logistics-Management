package com.logistics.controller;

import com.logistics.common.R;
import com.logistics.dto.AuthDto;
import com.logistics.security.SecurityUtils;
import com.logistics.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "认证管理")
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "用户注册")
    @PostMapping("/register")
    public R<Map<String, Object>> register(@Valid @RequestBody AuthDto.RegisterRequest req) {
        return R.ok(authService.register(req), "注册成功");
    }

    @Operation(summary = "用户登录")
    @PostMapping("/login")
    public R<Map<String, Object>> login(@Valid @RequestBody AuthDto.LoginRequest req) {
        return R.ok(authService.login(req), "登录成功");
    }

    @Operation(summary = "退出登录")
    @PostMapping("/logout")
    public R<Void> logout() {
        // 无状态 JWT：服务端不保存会话，前端丢弃 token 即可
        return R.ok(null, "已退出登录");
    }

    @Operation(summary = "获取当前用户资料")
    @GetMapping("/profile")
    public R<Map<String, Object>> profile() {
        return R.ok(authService.profile(SecurityUtils.currentUserId()));
    }

    @Operation(summary = "修改当前用户资料")
    @PutMapping("/profile")
    public R<Map<String, Object>> updateProfile(@RequestBody AuthDto.UpdateProfileRequest req) {
        return R.ok(authService.updateProfile(SecurityUtils.currentUserId(), req), "资料已更新");
    }

    @Operation(summary = "修改密码")
    @PutMapping("/password")
    public R<Void> changePassword(@Valid @RequestBody AuthDto.PasswordRequest req) {
        authService.changePassword(SecurityUtils.currentUserId(), req);
        return R.ok(null, "密码已修改");
    }
}
