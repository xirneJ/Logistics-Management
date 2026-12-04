package com.logistics.service;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 数据驾驶舱：所有指标均实时来自同一数据库，避免各页面口径不一致
 */
@Service
@RequiredArgsConstructor
public class DashboardService {

    private final JdbcTemplate jdbc;

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("MM-dd");

    // ---------------- 核心指标 ----------------

    public Map<String, Object> overview() {
        Map<String, Object> data = new LinkedHashMap<>();

        long totalOrders = count("SELECT COUNT(*) FROM logistics_order");
        long todayOrders = count("SELECT COUNT(*) FROM logistics_order WHERE DATE(create_time) = CURDATE()");
        long pending = count("SELECT COUNT(*) FROM logistics_order WHERE status = '待审核'");
        long audited = count("SELECT COUNT(*) FROM logistics_order WHERE status IN ('已审核','拣货中','待出库')");
        long shipping = count("SELECT COUNT(*) FROM logistics_order WHERE status = '运输中'");
        long completed = count("SELECT COUNT(*) FROM logistics_order WHERE status = '已签收'");
        long cancelled = count("SELECT COUNT(*) FROM logistics_order WHERE status = '已取消'");
        long abnormal = count("SELECT COUNT(*) FROM logistics_order WHERE status = '异常'");
        long openExceptions = count("SELECT COUNT(*) FROM logistics_exception WHERE status <> '已关闭'");
        long vehicles = count("SELECT COUNT(*) FROM transport_vehicle");
        long idleVehicles = count("SELECT COUNT(*) FROM transport_vehicle WHERE status = 'idle'");
        long deliveringVehicles = count("SELECT COUNT(*) FROM transport_vehicle WHERE status = 'delivering'");
        long couriers = count("SELECT COUNT(*) FROM courier_info");
        long onlineCouriers = count("SELECT COUNT(*) FROM courier_info WHERE status IN ('配送中','待命')");
        long todayDelivered = count("SELECT COUNT(*) FROM courier_task WHERE DATE(signed_at) = CURDATE()");
        long todaySignedOrders = count("SELECT COUNT(*) FROM logistics_order WHERE DATE(signed_at) = CURDATE()");
        Double avgLoad = jdbc.queryForObject("SELECT AVG(load_rate) FROM logistics_node", Double.class);
        Double avgOnTimeHours = jdbc.queryForObject(
                "SELECT AVG(TIMESTAMPDIFF(MINUTE, create_time, signed_at))/60 FROM logistics_order WHERE signed_at IS NOT NULL",
                Double.class);
        Double avgAmount = jdbc.queryForObject(
                "SELECT AVG(amount) FROM logistics_order WHERE status = '已签收'", Double.class);

        long validDenominator = totalOrders - cancelled;
        double completionRate = validDenominator <= 0 ? 0 : completed * 100.0 / validDenominator;

        data.put("totalOrders", totalOrders);
        data.put("todayOrders", todayOrders);
        data.put("pendingOrders", pending);
        data.put("auditedOrders", audited);
        data.put("shippingOrders", shipping);
        data.put("completedOrders", completed);
        data.put("cancelledOrders", cancelled);
        data.put("abnormalOrders", abnormal);
        data.put("exceptionOrders", openExceptions);
        data.put("totalVehicles", vehicles);
        data.put("availableVehicles", idleVehicles);
        data.put("deliveringVehicles", deliveringVehicles);
        data.put("totalCouriers", couriers);
        data.put("onlineCouriers", onlineCouriers);
        data.put("todayDelivered", todayDelivered);
        data.put("todaySignedOrders", todaySignedOrders);
        data.put("completionRate", round(completionRate, 1));
        data.put("avgDeliveryHours", round(avgOnTimeHours == null ? 0 : avgOnTimeHours, 1));
        data.put("avgAmount", round(avgAmount == null ? 0 : avgAmount, 2));
        data.put("nodeAvgLoad", round(avgLoad == null ? 0 : avgLoad, 1));
        data.put("vehicleUtilization", vehicles == 0 ? 0
                : round((vehicles - idleVehicles) * 100.0 / vehicles, 1));
        data.put("dataTime", new Date());
        return data;
    }

    // ---------------- 趋势 ----------------

    public Map<String, Object> trends(int days) {
        int n = Math.max(3, Math.min(days, 30));
        List<String> axis = new ArrayList<>();
        List<Long> created = new ArrayList<>();
        List<Long> signed = new ArrayList<>();
        List<Long> exceptions = new ArrayList<>();

        for (int i = n - 1; i >= 0; i--) {
            LocalDate d = LocalDate.now().minusDays(i);
            axis.add(d.format(DAY));
            created.add(count("SELECT COUNT(*) FROM logistics_order WHERE DATE(create_time) = '" + d + "'"));
            signed.add(count("SELECT COUNT(*) FROM logistics_order WHERE DATE(signed_at) = '" + d + "'"));
            exceptions.add(count("SELECT COUNT(*) FROM logistics_exception WHERE DATE(occur_time) = '" + d + "'"));
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("axis", axis);
        data.put("created", created);
        data.put("signed", signed);
        data.put("exceptions", exceptions);
        data.put("series", List.of(
                Map.of("name", "新增订单", "data", created),
                Map.of("name", "完成签收", "data", signed),
                Map.of("name", "异常数量", "data", exceptions)));
        return data;
    }

    // ---------------- 分布 ----------------

    public Map<String, Object> distribution() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("orderStatus", group("SELECT status AS name, COUNT(*) AS value FROM logistics_order GROUP BY status"));
        data.put("exceptionType", group("SELECT type AS name, COUNT(*) AS value FROM logistics_exception GROUP BY type"));
        data.put("vehicleType", group("SELECT vm.name AS name, COUNT(*) AS value FROM transport_vehicle v "
                + "JOIN vehicle_model vm ON vm.vehicle_key = v.vehicle_key GROUP BY vm.name"));
        data.put("nodeLoad", group("SELECT name, load_rate AS value FROM logistics_node ORDER BY load_rate DESC"));
        data.put("planVehicle", group("SELECT vm.name AS name, COUNT(*) AS value FROM transport_plan p "
                + "JOIN vehicle_model vm ON vm.vehicle_key = p.vehicle_key GROUP BY vm.name"));
        data.put("tempZone", group("SELECT temp_zone AS name, COUNT(*) AS value FROM logistics_order GROUP BY temp_zone"));
        return data;
    }

    /** KPI 卡片数据（与前端 8 个指标对应） */
    public Map<String, Object> kpis() {
        Map<String, Object> o = overview();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("orders", Map.of("value", o.get("totalOrders"), "label", "订单总量", "unit", "单"));
        data.put("today", Map.of("value", o.get("todayOrders"), "label", "今日订单", "unit", "单"));
        data.put("pending", Map.of("value", o.get("pendingOrders"), "label", "待揽收", "unit", "单"));
        data.put("shipping", Map.of("value", o.get("shippingOrders"), "label", "运输中", "unit", "单"));
        data.put("done", Map.of("value", o.get("completedOrders"), "label", "已完成", "unit", "单"));
        data.put("exceptions", Map.of("value", o.get("exceptionOrders"), "label", "异常订单", "unit", "单"));
        data.put("vehicles", Map.of("value", o.get("totalVehicles"), "label", "车辆总数", "unit", "辆"));
        data.put("available", Map.of("value", o.get("availableVehicles"), "label", "可用车辆", "unit", "辆"));
        data.put("couriers", Map.of("value", o.get("totalCouriers"), "label", "配送员", "unit", "人"));
        data.put("completionRate", Map.of("value", o.get("completionRate"), "label", "订单完成率", "unit", "%"));
        return data;
    }

    // ---------------- 工具 ----------------

    private long count(String sql) {
        Long v = jdbc.queryForObject(sql, Long.class);
        return v == null ? 0 : v;
    }

    private List<Map<String, Object>> group(String sql) {
        return jdbc.queryForList(sql);
    }

    private double round(Object v, int scale) {
        double d = v instanceof Number n ? n.doubleValue() : 0;
        BigDecimal bd = BigDecimal.valueOf(d).setScale(scale, java.math.RoundingMode.HALF_UP);
        return bd.doubleValue();
    }
}
