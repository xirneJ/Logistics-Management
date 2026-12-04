package com.logistics.common;

import java.util.List;
import java.util.Map;

/**
 * 订单状态机：集中定义合法流转，禁止已签收订单回退
 */
public final class OrderStatus {

    public static final String PENDING_AUDIT = "待审核";
    public static final String AUDITED = "已审核";
    public static final String PICKING = "拣货中";
    public static final String WAIT_OUTBOUND = "待出库";
    public static final String SHIPPING = "运输中";
    public static final String SIGNED = "已签收";
    public static final String CANCELLED = "已取消";
    public static final String EXCEPTION = "异常";

    public static final List<String> ALL = List.of(
            PENDING_AUDIT, AUDITED, PICKING, WAIT_OUTBOUND, SHIPPING, SIGNED, CANCELLED, EXCEPTION);

    /** 允许的下一状态 */
    private static final Map<String, List<String>> TRANSITIONS = Map.of(
            PENDING_AUDIT, List.of(AUDITED, CANCELLED, EXCEPTION),
            AUDITED, List.of(PICKING, CANCELLED, EXCEPTION),
            PICKING, List.of(WAIT_OUTBOUND, CANCELLED, EXCEPTION),
            WAIT_OUTBOUND, List.of(SHIPPING, CANCELLED, EXCEPTION),
            SHIPPING, List.of(SIGNED, EXCEPTION),
            EXCEPTION, List.of(SHIPPING, CANCELLED, SIGNED),
            SIGNED, List.of(),
            CANCELLED, List.of()
    );

    private OrderStatus() {
    }

    public static boolean canTransit(String from, String to) {
        if (from == null || to == null) {
            return false;
        }
        if (!ALL.contains(to)) {
            return false;
        }
        return TRANSITIONS.getOrDefault(from, List.of()).contains(to);
    }

    public static List<String> nextOf(String from) {
        return TRANSITIONS.getOrDefault(from, List.of());
    }

    /** 映射到前端三态：pending/shipping/delivered/exception */
    public static String statusKey(String status) {
        if (status == null) {
            return "pending";
        }
        return switch (status) {
            case SHIPPING -> "shipping";
            case SIGNED -> "delivered";
            case EXCEPTION -> "exception";
            default -> "pending";
        };
    }
}
