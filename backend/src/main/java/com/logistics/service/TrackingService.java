package com.logistics.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.logistics.common.BizException;
import com.logistics.common.OrderStatus;
import com.logistics.entity.*;
import com.logistics.mapper.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 物流实时追踪：所有对外数据结构均来自数据库，不虚构位置
 */
@Service
@RequiredArgsConstructor
public class TrackingService {

    private final LogisticsOrderMapper orderMapper;
    private final LogisticsTrackingMapper trackingMapper;
    private final CourierInfoMapper courierMapper;
    private final TransportVehicleMapper vehicleMapper;
    private final WarehouseMapper warehouseMapper;

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public Map<String, Object> trackingByCode(String trackingNo) {
        LogisticsOrder order = orderMapper.selectOne(Wrappers.<LogisticsOrder>lambdaQuery()
                .eq(LogisticsOrder::getTrackingNo, trackingNo));
        if (order == null) {
            throw BizException.notFound("未查询到该快递单号: " + trackingNo + "（演示数据请使用已存在的单号）");
        }
        List<LogisticsTracking> list = trackingMapper.selectList(Wrappers.<LogisticsTracking>lambdaQuery()
                .eq(LogisticsTracking::getOrderId, order.getId())
                .orderByAsc(LogisticsTracking::getSeq));

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("code", order.getTrackingNo());
        data.put("company", "银犁冷链速运");
        data.put("status", order.getStatus());
        data.put("statusKey", OrderStatus.statusKey(order.getStatus()));
        data.put("current", list.isEmpty() ? "暂无轨迹" : list.get(list.size() - 1).getNodeName());
        data.put("eta", order.getEta() == null ? "待调度" : order.getEta().format(TIME));
        data.put("sender", order.getSenderName());
        data.put("receiver", order.getReceiverName());
        data.put("weight", order.getWeightKg() + "kg");
        data.put("progress", progress(order.getStatus()));
        data.put("orderId", order.getId());

        // 车辆与快递员（有权限限制的字段单独返回）
        if (order.getVehicleId() != null) {
            TransportVehicle v = vehicleMapper.selectById(order.getVehicleId());
            if (v != null) {
                Map<String, Object> vm = new LinkedHashMap<>();
                vm.put("id", v.getId());
                vm.put("plate", v.getPlate());
                vm.put("model", v.getModel());
                vm.put("tempRange", v.getTempRange());
                vm.put("status", v.getStatus());
                data.put("vehicle", vm);
            }
        }
        if (order.getCourierId() != null) {
            CourierInfo c = courierMapper.selectById(order.getCourierId());
            if (c != null) {
                Map<String, Object> cm = new LinkedHashMap<>();
                cm.put("id", c.getId());
                cm.put("name", c.getName());
                cm.put("phone", maskPhone(c.getPhone()));
                cm.put("status", c.getStatus());
                data.put("courier", cm);
            }
        }
        if (order.getWarehouseId() != null) {
            Warehouse w = warehouseMapper.selectById(order.getWarehouseId());
            if (w != null) {
                data.put("warehouse", w.getName());
            }
        }

        List<Map<String, Object>> nodes = new ArrayList<>();
        for (int i = list.size() - 1; i >= 0; i--) {
            LogisticsTracking t = list.get(i);
            Map<String, Object> n = new LinkedHashMap<>();
            n.put("time", t.getOccurredAt() == null ? "" : t.getOccurredAt().format(TIME));
            n.put("title", t.getNodeName());
            n.put("desc", t.getDescription());
            n.put("done", Boolean.TRUE);
            n.put("icon", t.getIcon());
            nodes.add(n);
        }
        data.put("nodes", nodes);
        data.put("dataSource", "simulate");
        data.put("dataSourceNote", "当前坐标与轨迹为演示模拟数据，非真实 GPS 定位");
        return data;
    }

    public List<Map<String, Object>> timeline(String trackingNo) {
        Object nodes = trackingByCode(trackingNo).get("nodes");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> list = (List<Map<String, Object>>) nodes;
        return list;
    }

    public Map<String, Object> location(String trackingNo) {
        Map<String, Object> base = trackingByCode(trackingNo);
        String orderId = String.valueOf(base.get("orderId"));
        LogisticsTracking last = trackingMapper.selectOne(Wrappers.<LogisticsTracking>lambdaQuery()
                .eq(LogisticsTracking::getOrderId, orderId)
                .orderByDesc(LogisticsTracking::getSeq).last("limit 1"));
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("trackingNo", trackingNo);
        data.put("nodeName", last == null ? null : last.getNodeName());
        data.put("address", last == null ? null : last.getAddress());
        data.put("lng", last == null ? null : last.getLng());
        data.put("lat", last == null ? null : last.getLat());
        data.put("status", last == null ? null : last.getStatus());
        data.put("occurredAt", last == null || last.getOccurredAt() == null ? null : last.getOccurredAt().format(TIME));
        data.put("dataSource", "simulate");
        data.put("note", "演示数据：坐标为模拟值，未接入真实 GPS");
        return data;
    }

    /** 物流进度百分比 */
    public int progress(String status) {
        if (status == null) {
            return 0;
        }
        return switch (status) {
            case OrderStatus.PENDING_AUDIT -> 8;
            case OrderStatus.AUDITED -> 20;
            case OrderStatus.PICKING -> 34;
            case OrderStatus.WAIT_OUTBOUND -> 46;
            case OrderStatus.SHIPPING -> 68;
            case OrderStatus.SIGNED -> 100;
            case OrderStatus.EXCEPTION -> 45;
            default -> 0;
        };
    }

    /** 联系方式脱敏：仅展示后四位 */
    private String maskPhone(String phone) {
        if (phone == null || phone.length() < 7) {
            return phone;
        }
        return phone.substring(0, phone.length() - 8) + "****" + phone.substring(phone.length() - 4);
    }
}
