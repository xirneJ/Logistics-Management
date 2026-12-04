package com.logistics.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

/**
 * JWT 生成与解析
 */
@Slf4j
@Component
public class JwtTokenProvider {

    private final SecretKey key;
    private final long expireMillis;

    public JwtTokenProvider(@Value("${logistics.jwt.secret}") String secret,
                            @Value("${logistics.jwt.expire-minutes:720}") long expireMinutes) {
        this.key = buildKey(secret);
        this.expireMillis = expireMinutes * 60_000L;
    }

    /**
     * 兼容两种密钥写法：
     * 1) Base64 编码串（默认配置、openssl rand -base64 生成）；
     * 2) 任意明文随机串（部署时常见，直接用 UTF-8 字节）。
     * 两种情况都要求最终密钥不少于 32 字节，否则 HS256 强度不足。
     */
    private static SecretKey buildKey(String secret) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("[启动失败] JWT_SECRET 不能为空");
        }
        byte[] bytes;
        try {
            byte[] decoded = Decoders.BASE64.decode(secret);
            bytes = decoded.length >= 32 ? decoded : secret.getBytes(StandardCharsets.UTF_8);
        } catch (RuntimeException e) {
            // 非 Base64（含 - _ 等字符）时按明文处理
            bytes = secret.getBytes(StandardCharsets.UTF_8);
        }
        if (bytes.length < 32) {
            throw new IllegalStateException("[启动失败] JWT_SECRET 强度不足，至少需要 32 字节（当前 "
                    + bytes.length + " 字节）");
        }
        return Keys.hmacShaKeyFor(bytes);
    }

    public String generateToken(Long userId, String username, List<String> roles) {
        Date now = new Date();
        return Jwts.builder()
                .subject(username)
                .claim("uid", userId)
                .claim("roles", roles)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expireMillis))
                .signWith(key)
                .compact();
    }

    public Claims parse(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }

    public String getUsername(String token) {
        return parse(token).getSubject();
    }

    public boolean validate(String token) {
        try {
            parse(token);
            return true;
        } catch (Exception e) {
            log.debug("JWT 校验失败: {}", e.getMessage());
            return false;
        }
    }

    public long getExpireMillis() {
        return expireMillis;
    }
}
