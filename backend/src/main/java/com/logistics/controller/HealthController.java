package com.logistics.controller;

import com.logistics.common.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 健康检查：区分「应用存活」与「数据库可用」。
 * 数据库不可用时快速返回 HTTP 503（最多等待 2 秒），供 Docker healthcheck 与部署脚本判定。
 */
@Tag(name = "系统健康")
@RestController
@RequestMapping("/api/v1")
public class HealthController {

    /** 数据库探活专用线程池，避免连接池挂起拖死健康检查 */
    private static final ExecutorService PROBE_POOL = Executors.newFixedThreadPool(2, new ThreadFactory() {
        private final AtomicInteger seq = new AtomicInteger(1);

        @Override
        public Thread newThread(Runnable r) {
            Thread t = new Thread(r, "health-probe-" + seq.getAndIncrement());
            t.setDaemon(true);
            return t;
        }
    });

    private static final long PROBE_TIMEOUT_MS = 2000L;

    private final JdbcTemplate jdbcTemplate;

    @Value("${logistics.simulate.enabled:true}")
    private boolean simulateEnabled;

    @Value("${spring.profiles.active:default}")
    private String profile;

    public HealthController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Operation(summary = "健康检查（数据库异常返回 503）")
    @GetMapping("/health")
    public ResponseEntity<R<Map<String, Object>>> health() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("time", LocalDateTime.now());
        data.put("profile", profile);
        data.put("simulateEnabled", simulateEnabled);

        long start = System.currentTimeMillis();
        String dbDetail;
        boolean dbUp = false;
        Future<Integer> future = PROBE_POOL.submit(() -> jdbcTemplate.queryForObject("SELECT 1", Integer.class));
        try {
            Integer one = future.get(PROBE_TIMEOUT_MS, TimeUnit.MILLISECONDS);
            dbUp = one != null && one == 1;
            dbDetail = dbUp ? "UP" : "DOWN";
        } catch (TimeoutException e) {
            future.cancel(true);
            dbDetail = "DOWN: timeout";
        } catch (ExecutionException e) {
            dbDetail = "DOWN: " + e.getCause().getClass().getSimpleName();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            dbDetail = "DOWN: interrupted";
        }
        long cost = System.currentTimeMillis() - start;

        data.put("database", dbDetail);
        data.put("databaseLatencyMs", cost);
        data.put("status", dbUp ? "UP" : "DOWN");
        if (!dbUp) {
            data.put("hint", "数据库不可用：请检查 DB_HOST / DB_USER / DB_PASSWORD 与 MySQL 容器状态");
        }

        R<Map<String, Object>> body = dbUp ? R.ok(data) : R.fail(503, "数据库不可用");
        if (!dbUp) {
            body.setData(data);
        }
        return ResponseEntity.status(dbUp ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE).body(body);
    }

    @PreDestroy
    void shutdown() {
        PROBE_POOL.shutdownNow();
    }
}
