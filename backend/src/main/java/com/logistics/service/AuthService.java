package com.logistics.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.logistics.common.BizException;
import com.logistics.dto.AuthDto;
import com.logistics.entity.SysUser;
import com.logistics.entity.SysUserRole;
import com.logistics.mapper.SysRoleMapper;
import com.logistics.mapper.SysUserMapper;
import com.logistics.mapper.SysUserRoleMapper;
import com.logistics.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 认证与账号服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;

    @Value("${logistics.security.login-fail-limit:5}")
    private int failLimit;
    @Value("${logistics.security.login-fail-lock-minutes:15}")
    private int lockMinutes;

    /** 登录失败计数：username -> [count, lockUntilMillis] */
    private final Map<String, long[]> failCache = new ConcurrentHashMap<>();

    @Transactional
    public Map<String, Object> register(AuthDto.RegisterRequest req) {
        Long exists = userMapper.selectCount(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, req.getUsername()));
        if (exists != null && exists > 0) {
            throw new BizException("账号已存在: " + req.getUsername());
        }
        SysUser user = new SysUser();
        user.setUsername(req.getUsername());
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setRealName(req.getRealName());
        user.setPhone(req.getPhone());
        user.setEmail(req.getEmail());
        user.setDept(req.getDept());
        user.setStatus(1);
        userMapper.insert(user);

        Long roleId = roleMapper.selectOne(Wrappers.<com.logistics.entity.SysRole>lambdaQuery()
                .eq(com.logistics.entity.SysRole::getCode, "USER")).getId();
        SysUserRole ur = new SysUserRole();
        ur.setUserId(user.getId());
        ur.setRoleId(roleId);
        userRoleMapper.insert(ur);

        return Map.of("id", user.getId(), "username", user.getUsername(), "realName", user.getRealName());
    }

    public Map<String, Object> login(AuthDto.LoginRequest req) {
        String username = req.getUsername().trim();
        checkLock(username);

        SysUser user = userMapper.selectOne(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, username));
        if (user == null || !passwordEncoder.matches(req.getPassword(), user.getPassword())) {
            recordFail(username);
            throw new BizException(401, "账号或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BizException(403, "账号已被停用，请联系管理员");
        }
        failCache.remove(username);

        List<String> roles = roleMapper.selectRoleCodesByUserId(user.getId());
        String token = tokenProvider.generateToken(user.getId(), user.getUsername(), roles);

        user.setLastLoginAt(LocalDateTime.now());
        userMapper.updateById(user);

        Map<String, Object> data = new HashMap<>();
        data.put("token", token);
        data.put("tokenType", "Bearer");
        data.put("expiresIn", tokenProvider.getExpireMillis() / 1000);
        data.put("user", toProfile(user, roles));
        return data;
    }

    public Map<String, Object> profile(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw BizException.notFound("用户不存在");
        }
        return toProfile(user, roleMapper.selectRoleCodesByUserId(userId));
    }

    @Transactional
    public Map<String, Object> updateProfile(Long userId, AuthDto.UpdateProfileRequest req) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw BizException.notFound("用户不存在");
        }
        if (req.getRealName() != null) user.setRealName(req.getRealName());
        if (req.getPhone() != null) user.setPhone(req.getPhone());
        if (req.getEmail() != null) user.setEmail(req.getEmail());
        if (req.getDept() != null) user.setDept(req.getDept());
        userMapper.updateById(user);
        return toProfile(user, roleMapper.selectRoleCodesByUserId(userId));
    }

    @Transactional
    public void changePassword(Long userId, AuthDto.PasswordRequest req) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw BizException.notFound("用户不存在");
        }
        if (!passwordEncoder.matches(req.getOldPassword(), user.getPassword())) {
            throw new BizException("原密码不正确");
        }
        user.setPassword(passwordEncoder.encode(req.getNewPassword()));
        userMapper.updateById(user);
    }

    private Map<String, Object> toProfile(SysUser u, List<String> roles) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", u.getId());
        m.put("username", u.getUsername());
        m.put("realName", u.getRealName());
        m.put("phone", maskPhone(u.getPhone()));
        m.put("phoneRaw", u.getPhone());
        m.put("email", u.getEmail());
        m.put("dept", u.getDept());
        m.put("status", u.getStatus());
        m.put("roles", roles);
        m.put("lastLoginAt", u.getLastLoginAt());
        return m;
    }

    /** 敏感信息脱敏 */
    private String maskPhone(String phone) {
        if (phone == null || phone.length() < 7) {
            return phone;
        }
        return phone.substring(0, phone.length() - 8) + "****" + phone.substring(phone.length() - 4);
    }

    private void checkLock(String username) {
        long[] st = failCache.get(username);
        if (st != null && st[1] > System.currentTimeMillis()) {
            long minutes = (st[1] - System.currentTimeMillis()) / 60000 + 1;
            throw new BizException(429, "登录失败次数过多，请 " + minutes + " 分钟后再试");
        }
    }

    private void recordFail(String username) {
        long[] st = failCache.computeIfAbsent(username, k -> new long[]{0, 0});
        synchronized (st) {
            st[0]++;
            if (st[0] >= failLimit) {
                st[1] = System.currentTimeMillis() + lockMinutes * 60_000L;
                st[0] = 0;
                log.warn("账号 {} 登录失败次数超限，锁定 {} 分钟", username, lockMinutes);
            }
        }
    }
}
