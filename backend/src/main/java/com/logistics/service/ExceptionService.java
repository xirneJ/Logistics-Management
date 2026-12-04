package com.logistics.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.logistics.common.BizException;
import com.logistics.entity.ExceptionRecord;
import com.logistics.entity.LogisticsException;
import com.logistics.mapper.ExceptionRecordMapper;
import com.logistics.mapper.LogisticsExceptionMapper;
import com.logistics.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.*;

/**
 * 物流异常：自动/手动创建、分级、处理流转与归档
 */
@Service
@RequiredArgsConstructor
public class ExceptionService {

    private final LogisticsExceptionMapper exceptionMapper;
    private final ExceptionRecordMapper recordMapper;

    public List<Map<String, Object>> list(String types, String status, String level, String keyword) {
        List<String> typeList = new ArrayList<>();
        if (StringUtils.hasText(types)) {
            for (String t : types.split(",")) {
                if (StringUtils.hasText(t)) {
                    typeList.add(t.trim());
                }
            }
        }
        List<LogisticsException> list = exceptionMapper.selectList(Wrappers.<LogisticsException>lambdaQuery()
                .in(!typeList.isEmpty(), LogisticsException::getType, typeList)
                .eq(StringUtils.hasText(status), LogisticsException::getStatus, status)
                .eq(StringUtils.hasText(level), LogisticsException::getLevel, level)
                .and(StringUtils.hasText(keyword), w -> w.like(LogisticsException::getId, keyword)
                        .or().like(LogisticsException::getDescription, keyword)
                        .or().like(LogisticsException::getOwner, keyword))
                // 高风险优先
                .orderByAsc(LogisticsException::getLevel)
                .orderByDesc(LogisticsException::getOccurTime));

        // level 排序需要 high 优先：重新按权重排序
        list.sort((a, b) -> {
            int wa = levelWeight(a.getLevel());
            int wb = levelWeight(b.getLevel());
            if (wa != wb) {
                return Integer.compare(wb, wa);
            }
            return b.getOccurTime().compareTo(a.getOccurTime());
        });

        List<Map<String, Object>> result = new ArrayList<>();
        for (LogisticsException e : list) {
            result.add(toVo(e, false));
        }
        return result;
    }

    private int levelWeight(String level) {
        return switch (level == null ? "" : level) {
            case "high" -> 3;
            case "medium" -> 2;
            default -> 1;
        };
    }

    public Map<String, Object> detail(String id) {
        LogisticsException e = exceptionMapper.selectById(id);
        if (e == null) {
            throw BizException.notFound("异常记录不存在: " + id);
        }
        return toVo(e, true);
    }

    private Map<String, Object> toVo(LogisticsException e, boolean withLogs) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", e.getId());
        m.put("code", e.getCode());
        m.put("type", e.getType());
        m.put("level", e.getLevel());
        m.put("status", e.getStatus());
        m.put("orderId", e.getOrderId());
        m.put("batchId", e.getBatchId());
        m.put("vehicleId", e.getVehicleId());
        m.put("warehouseId", e.getWarehouseId());
        m.put("customer", e.getCustomer());
        m.put("courier", e.getCourier());
        m.put("location", e.getLocation());
        m.put("time", e.getOccurTime());
        m.put("desc", e.getDescription());
        m.put("description", e.getDescription());
        m.put("suggestion", e.getSuggestion());
        m.put("owner", e.getOwner());
        m.put("progress", e.getProgress());
        if (withLogs) {
            m.put("logs", recordMapper.selectList(Wrappers.<ExceptionRecord>lambdaQuery()
                    .eq(ExceptionRecord::getExceptionId, e.getId())
                    .orderByAsc(ExceptionRecord::getCreatedAt)));
        }
        return m;
    }

    @Transactional
    public Map<String, Object> create(Map<String, Object> body) {
        Long count = exceptionMapper.selectCount(null);
        LogisticsException e = new LogisticsException();
        e.setId("EX-" + (1001 + (count == null ? 0 : count)));
        e.setCode("EXC" + System.currentTimeMillis());
        e.setType(String.valueOf(body.getOrDefault("type", "配送延迟")));
        e.setLevel(String.valueOf(body.getOrDefault("level", "medium")));
        e.setStatus("待处理");
        e.setOrderId(str(body.get("orderId")));
        e.setBatchId(str(body.get("batchId")));
        e.setVehicleId(str(body.get("vehicleId")));
        e.setWarehouseId(str(body.get("warehouseId")));
        e.setCustomer(str(body.get("customer")));
        e.setCourier(str(body.get("courier")));
        e.setLocation(str(body.get("location")));
        e.setOccurTime(LocalDateTime.now());
        e.setDescription(str(body.get("desc")) != null ? str(body.get("desc")) : str(body.get("description")));
        e.setSuggestion(str(body.get("suggestion")));
        e.setOwner(str(body.get("owner")));
        e.setProgress(0);
        exceptionMapper.insert(e);
        addRecord(e.getId(), "发现异常", SecurityUtils.currentUsername(), "手动创建异常记录");
        return toVo(e, true);
    }

    @Transactional
    public Map<String, Object> handle(String id, String action, String owner, String result, String suggestion) {
        LogisticsException e = exceptionMapper.selectById(id);
        if (e == null) {
            throw BizException.notFound("异常记录不存在");
        }
        String operator = SecurityUtils.currentUsername();

        if ("已关闭".equals(e.getStatus()) && !"reopen".equals(action)) {
            throw new BizException("该异常已关闭，请勿重复处理");
        }

        switch (action == null ? "" : action) {
            case "assign" -> {
                if (owner == null || owner.isBlank()) {
                    throw new BizException("必须指定责任人");
                }
                e.setOwner(owner);
                e.setProgress(10);
                if (suggestion != null) {
                    e.setSuggestion(suggestion);
                }
                addRecord(id, "人工确认", operator, "指派责任人: " + owner);
            }
            case "start" -> {
                e.setStatus("处理中");
                e.setProgress(Math.max(e.getProgress() == null ? 0 : e.getProgress(), 40));
                addRecord(id, "执行处理", operator, result != null ? result : "开始处理异常");
            }
            case "finish" -> {
                e.setStatus("已关闭");
                e.setProgress(100);
                if (result != null) {
                    addRecord(id, "记录结果", operator, result);
                }
                addRecord(id, "完成关闭", operator, "异常处理完成并关闭");
            }
            case "reopen" -> {
                e.setStatus("处理中");
                e.setProgress(40);
                addRecord(id, "执行处理", operator, "异常重新打开");
            }
            default -> throw new BizException("不支持的处理动作: " + action);
        }
        exceptionMapper.updateById(e);
        return toVo(e, true);
    }

    private void addRecord(String exceptionId, String step, String operator, String note) {
        ExceptionRecord r = new ExceptionRecord();
        r.setExceptionId(exceptionId);
        r.setStep(step);
        r.setOperator(operator);
        r.setNote(note);
        r.setCreatedAt(LocalDateTime.now());
        recordMapper.insert(r);
    }

    public Map<String, Object> stats() {
        List<LogisticsException> all = exceptionMapper.selectList(null);
        Map<String, Long> byType = new LinkedHashMap<>();
        Map<String, Long> byLevel = new LinkedHashMap<>();
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (LogisticsException e : all) {
            byType.merge(e.getType(), 1L, Long::sum);
            byLevel.merge(e.getLevel(), 1L, Long::sum);
            byStatus.merge(e.getStatus(), 1L, Long::sum);
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("total", all.size());
        data.put("byType", byType);
        data.put("byLevel", byLevel);
        data.put("byStatus", byStatus);
        return data;
    }

    private String str(Object o) {
        return o == null ? null : String.valueOf(o);
    }
}
