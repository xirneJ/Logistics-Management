package com.logistics.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.logistics.entity.OperationLog;
import com.logistics.mapper.OperationLogMapper;
import com.logistics.security.LoginUser;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.util.Arrays;

/**
 * 操作日志：记录所有写操作（POST/PUT/DELETE），失败也记录
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class OperationLogAspect {

    private final OperationLogMapper logMapper;
    private final ObjectMapper objectMapper;

    @Value("${logistics.security.log-params:true}")
    private boolean logParams;

    @Around("execution(* com.logistics.controller..*(..))")
    public Object around(ProceedingJoinPoint pjp) throws Throwable {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) {
            return pjp.proceed();
        }
        HttpServletRequest req = attrs.getRequest();
        String method = req.getMethod();
        boolean writeOp = "POST".equals(method) || "PUT".equals(method) || "DELETE".equals(method);
        if (!writeOp) {
            return pjp.proceed();
        }

        long start = System.currentTimeMillis();
        boolean success = true;
        try {
            return pjp.proceed();
        } catch (Throwable t) {
            success = false;
            throw t;
        } finally {
            try {
                OperationLog log = new OperationLog();
                Authentication auth = SecurityContextHolder.getContext().getAuthentication();
                if (auth != null && auth.getPrincipal() instanceof LoginUser lu) {
                    log.setUserId(lu.getId());
                    log.setUsername(lu.getUsername());
                }
                log.setModule(pjp.getSignature().getDeclaringType().getSimpleName());
                log.setAction(pjp.getSignature().getName());
                log.setMethod(method);
                log.setUri(req.getRequestURI());
                log.setIp(clientIp(req));
                log.setSuccess(success ? 1 : 0);
                log.setCostMs((int) (System.currentTimeMillis() - start));
                log.setCreatedAt(LocalDateTime.now());
                if (logParams && writeOp) {
                    String params = safeArgs(pjp.getArgs());
                    log.setParams(params.length() > 2000 ? params.substring(0, 2000) : params);
                }
                logMapper.insert(log);
            } catch (Exception e) {
                log.debug("操作日志写入失败: {}", e.getMessage());
            }
        }
    }

    private String safeArgs(Object[] args) {
        try {
            Object[] filtered = Arrays.stream(args)
                    .filter(a -> !(a instanceof HttpServletRequest) && !(a instanceof jakarta.servlet.http.HttpServletResponse))
                    .toArray();
            return objectMapper.writeValueAsString(filtered);
        } catch (Exception e) {
            return "[]";
        }
    }

    private String clientIp(HttpServletRequest req) {
        String ip = req.getHeader("X-Forwarded-For");
        if (ip != null && !ip.isBlank()) {
            return ip.split(",")[0].trim();
        }
        return req.getRemoteAddr();
    }
}
