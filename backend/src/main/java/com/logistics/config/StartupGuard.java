package com.logistics.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.Arrays;

/**
 * 启动护栏：生产环境禁止使用空 JWT 密钥，并确保数据库凭据由环境注入。
 */
@Slf4j
@Component
public class StartupGuard implements ApplicationRunner {

    private final Environment env;

    @Value("${logistics.jwt.secret:}")
    private String jwtSecret;

    public StartupGuard(Environment env) {
        this.env = env;
    }

    @Override
    public void run(ApplicationArguments args) {
        boolean prod = Arrays.stream(env.getActiveProfiles()).anyMatch(p -> p.startsWith("prod"));
        if (!prod) {
            return;
        }
        if (jwtSecret == null || jwtSecret.isBlank()) {
            throw new IllegalStateException("[启动失败] 生产环境必须配置 JWT_SECRET 环境变量");
        }
        if (jwtSecret.length() < 32) {
            throw new IllegalStateException("[启动失败] JWT_SECRET 长度不足 32，请更换更长的密钥");
        }
        // 数据库口令：不允许为空，也不允许把未解析的占位符当口令使用
        String dbPassword = env.getProperty("spring.datasource.password", "");
        String dbUsername = env.getProperty("spring.datasource.username", "");
        if (dbPassword == null || dbPassword.isBlank() || dbPassword.contains("${")) {
            throw new IllegalStateException("[启动失败] 生产环境必须通过 DB_PASSWORD 环境变量注入数据库口令");
        }
        if (dbUsername == null || dbUsername.isBlank() || dbUsername.contains("${")) {
            throw new IllegalStateException("[启动失败] 生产环境必须通过 DB_USER 环境变量注入数据库账号");
        }
        log.info("启动护栏校验通过：profile={}, jwtSecret/dbPassword 已自定义", String.join(",", env.getActiveProfiles()));
    }
}
