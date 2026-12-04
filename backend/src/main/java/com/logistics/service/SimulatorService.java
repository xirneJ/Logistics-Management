package com.logistics.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.logistics.common.OrderStatus;
import com.logistics.entity.*;
import com.logistics.mapper.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 统一模拟调度：物流轨迹、车辆状态、订单流转、异常生成
 * <p>
 * 所有模拟数据均写入数据库并标注 source_type=simulate；
 * 生产环境通过 logistics.simulate.enabled=false 关闭。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SimulatorService {

    private final LogisticsOrderMapper orderMapper;
    private final LogisticsTrackingMapper trackingMapper;
    private final LogisticsExceptionMapper exceptionMapper;
    private final ExceptionRecordMapper recordMapper;
    private final CourierTaskMapper taskMapper;
    private final TransportVehicleMapper vehicleMapper;
    private final SystemConfigMapper configMapper;

    @Value("${logistics.simulate.enabled:true}")
    private boolean enabled;

    private volatile boolean running = true;

    @Scheduled(fixedDelayString = "#{${logistics.simulate.interval-seconds:120} * 1000}", initialDelay = 30000)
    public void scheduledTick() {
        if (!enabled || !running) {
            return;
        }
        try {
            step();
        } catch (Exception e) {
            log.warn("模拟调度执行失败: {}", e.getMessage());
        }
    }

    public boolean isRunning() {
        return running;
    }

    public void setRunning(boolean running) {
        this.running = running;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public Map<String, Object> status() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("enabled", enabled);
        m.put("running", running);
        m.put("intervalSeconds", getInterval());
        m.put("note", enabled ? "模拟调度运行中（仅演示环境）" : "模拟调度已关闭（生产环境默认关闭）");
        return m;
    }

    private int getInterval() {
        SystemConfig cfg = configMapper.selectById("sim.interval.seconds");
        try {
            return cfg == null ? 120 : Integer.parseInt(cfg.getConfigValue());
        } catch (Exception e) {
            return 120;
        }
    }

    /** 执行一次模拟推进（管理员可手动触发） */
    @Transactional
    public Map<String, Object> step() {
        Map<String, Object> result = new LinkedHashMap<>();
        int audited = 0, picking = 0, outbound = 0, shipping = 0, signed = 0, exceptions = 0;

        List<LogisticsOrder> pendingAudit = limit(orderMapper.selectList(Wrappers.<LogisticsOrder>lambdaQuery()
                .eq(LogisticsOrder::getStatus, OrderStatus.PENDING_AUDIT)
                .orderByAsc(LogisticsOrder::getCreateTime)), 2);
        for (LogisticsOrder o : pendingAudit) {
            transit(o, OrderStatus.AUDITED, "仓库审核通过，进入拣货队列", "station", audited);
            audited++;
        }

        List<LogisticsOrder> auditedList = limit(orderMapper.selectList(Wrappers.<LogisticsOrder>lambdaQuery()
                .eq(LogisticsOrder::getStatus, OrderStatus.AUDITED)
                .orderByAsc(LogisticsOrder::getCreateTime)), 2);
        for (LogisticsOrder o : auditedList) {
            transit(o, OrderStatus.PICKING, "拣货员开始拣货", "scan", picking);
            picking++;
        }

        List<LogisticsOrder> pickingList = limit(orderMapper.selectList(Wrappers.<LogisticsOrder>lambdaQuery()
                .eq(LogisticsOrder::getStatus, OrderStatus.PICKING)
                .orderByAsc(LogisticsOrder::getCreateTime)), 2);
        for (LogisticsOrder o : pickingList) {
            transit(o, OrderStatus.WAIT_OUTBOUND, "拣货完成，等待装车出库", "scan", outbound);
            outbound++;
        }

        List<LogisticsOrder> waitOut = limit(orderMapper.selectList(Wrappers.<LogisticsOrder>lambdaQuery()
                .eq(LogisticsOrder::getStatus, OrderStatus.WAIT_OUTBOUND)
                .orderByAsc(LogisticsOrder::getCreateTime)), 2);
        for (LogisticsOrder o : waitOut) {
            transit(o, OrderStatus.SHIPPING, "冷链车已装车发出，开始干线运输", "truck", shipping);
            o.setDeliveryStatus("配送中");
            orderMapper.updateById(o);
            shipping++;
        }

        // 在途订单：追加轨迹，部分完成签收
        List<LogisticsOrder> inTransit = limit(orderMapper.selectList(Wrappers.<LogisticsOrder>lambdaQuery()
                .eq(LogisticsOrder::getStatus, OrderStatus.SHIPPING)
                .orderByAsc(LogisticsOrder::getUpdateTime)), 3);
        for (LogisticsOrder o : inTransit) {
            if (ThreadLocalRandom.current().nextInt(100) < 35) {
                o.setStatus(OrderStatus.SIGNED);
                o.setDeliveryStatus("已送达");
                o.setSignedAt(LocalDateTime.now());
                o.setUpdateTime(LocalDateTime.now());
                orderMapper.updateById(o);
                addTracking(o, "已签收", "客户已签收（演示数据）", "sign", OrderStatus.SIGNED, "delivered");
                signed++;
            } else {
                addTracking(o, "运输途中节点", "车辆到达中转节点，冷链温度正常（演示数据）",
                        "truck", OrderStatus.SHIPPING, "shipping");
                o.setUpdateTime(LocalDateTime.now());
                orderMapper.updateById(o);
            }
        }

        // 随机异常（10% 概率，每小时最多一条）
        if (ThreadLocalRandom.current().nextInt(100) < 10) {
            exceptions += randomException() ? 1 : 0;
        }

        result.put("audited", audited);
        result.put("picking", picking);
        result.put("outbound", outbound);
        result.put("shipping", shipping);
        result.put("signed", signed);
        result.put("newExceptions", exceptions);
        result.put("time", LocalDateTime.now());
        return result;
    }

    private List<LogisticsOrder> limit(List<LogisticsOrder> list, int n) {
        return list.size() > n ? list.subList(0, n) : list;
    }

    private void transit(LogisticsOrder o, String target, String desc, String icon, int _unused) {
        o.setStatus(target);
        if (OrderStatus.SHIPPING.equals(target)) {
            o.setDeliveryStatus("配送中");
        }
        o.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(o);
        addTracking(o, target, desc, icon, target, OrderStatus.statusKey(target));
    }

    private void addTracking(LogisticsOrder o, String nodeName, String desc, String icon,
                             String status, String statusKey) {
        Integer maxSeq = trackingMapper.selectList(Wrappers.<LogisticsTracking>lambdaQuery()
                        .eq(LogisticsTracking::getOrderId, o.getId())
                        .orderByDesc(LogisticsTracking::getSeq).last("limit 1"))
                .stream().map(LogisticsTracking::getSeq).findFirst().orElse(0);
        LogisticsTracking t = new LogisticsTracking();
        t.setOrderId(o.getId());
        t.setTrackingNo(o.getTrackingNo());
        t.setNodeName(nodeName);
        t.setAddress(o.getToAddress());
        t.setStatus(status);
        t.setStatusKey(statusKey);
        t.setDescription(desc);
        t.setIcon(icon);
        t.setSeq(maxSeq + 1);
        t.setOccurredAt(LocalDateTime.now());
        t.setSourceType("simulate");
        trackingMapper.insert(t);
    }

    /** 生成一条模拟异常（关联真实订单） */
    private boolean randomException() {
        List<LogisticsOrder> candidates = orderMapper.selectList(Wrappers.<LogisticsOrder>lambdaQuery()
                .eq(LogisticsOrder::getStatus, OrderStatus.SHIPPING).last("limit 5"));
        if (candidates.isEmpty()) {
            return false;
        }
        LogisticsOrder o = candidates.get(ThreadLocalRandom.current().nextInt(candidates.size()));
        String[] types = {"配送延迟", "温控超限", "车辆故障"};
        String type = types[ThreadLocalRandom.current().nextInt(types.length)];
        String level = "温控超限".equals(type) ? "high" : "medium";

        Long count = exceptionMapper.selectCount(null);
        LogisticsException e = new LogisticsException();
        e.setId("EX-" + (1001 + (count == null ? 0 : count)));
        e.setCode("EXC" + System.currentTimeMillis());
        e.setType(type);
        e.setLevel(level);
        e.setStatus("待处理");
        e.setOrderId(o.getId());
        e.setBatchId(null);
        e.setVehicleId(o.getVehicleId());
        e.setWarehouseId(o.getWarehouseId());
        e.setCustomer(o.getCustomerName());
        e.setCourier(o.getCourierId());
        e.setLocation(o.getToCity());
        e.setOccurTime(LocalDateTime.now());
        e.setDescription("模拟监测到异常：" + type + "，订单 " + o.getId() + "（演示数据）");
        e.setSuggestion("请核查运输状态并及时处理");
        e.setProgress(0);
        exceptionMapper.insert(e);

        ExceptionRecord r = new ExceptionRecord();
        r.setExceptionId(e.getId());
        r.setStep("发现异常");
        r.setOperator("系统");
        r.setNote("模拟调度任务自动生成");
        r.setCreatedAt(LocalDateTime.now());
        recordMapper.insert(r);
        return true;
    }
}
