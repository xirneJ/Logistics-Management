package com.logistics.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.logistics.common.BizException;
import com.logistics.common.OrderStatus;
import com.logistics.entity.*;
import com.logistics.mapper.*;
import com.logistics.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 快递员与配送任务
 */
@Service
@RequiredArgsConstructor
public class CourierService {

    private final CourierInfoMapper courierMapper;
    private final CourierTaskMapper taskMapper;
    private final LogisticsOrderMapper orderMapper;
    private final TransportVehicleMapper vehicleMapper;
    private final ReceiptMapper receiptMapper;
    private final OrderService orderService;

    private static final DateTimeFormatter ID_TIME = DateTimeFormatter.ofPattern("yyMMdd");

    public List<Map<String, Object>> list(String keyword, String status) {
        List<CourierInfo> list = courierMapper.selectList(Wrappers.<CourierInfo>lambdaQuery()
                .eq(StringUtils.hasText(status), CourierInfo::getStatus, status)
                .and(StringUtils.hasText(keyword), w -> w.like(CourierInfo::getName, keyword)
                        .or().like(CourierInfo::getPhone, keyword)
                        .or().like(CourierInfo::getArea, keyword))
                .orderByAsc(CourierInfo::getId));
        List<Map<String, Object>> result = new ArrayList<>();
        for (CourierInfo c : list) {
            result.add(toVo(c));
        }
        return result;
    }

    private Map<String, Object> toVo(CourierInfo c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("workNo", c.getWorkNo());
        m.put("name", c.getName());
        m.put("phone", maskPhone(c.getPhone()));
        m.put("phoneRaw", c.getPhone());
        m.put("area", c.getArea());
        m.put("vehicleId", c.getVehicleId());
        m.put("status", c.getStatus());
        m.put("todayCount", c.getTodayCount());
        m.put("finished", c.getFinished());
        m.put("rating", c.getRating());
        m.put("lng", c.getLng());
        m.put("lat", c.getLat());
        m.put("routeFrom", c.getRouteFrom());
        m.put("routeTo", c.getRouteTo());
        m.put("note", c.getNote());
        m.put("joinedAt", c.getJoinedAt());
        int total = (c.getFinished() == null ? 0 : c.getFinished()) + (c.getTodayCount() == null ? 0 : c.getTodayCount());
        m.put("finishRate", total == 0 ? 0 : Math.round((c.getFinished() == null ? 0 : c.getFinished()) * 100.0 / total));
        return m;
    }

    public Map<String, Object> detail(String id) {
        CourierInfo c = courierMapper.selectById(id);
        if (c == null) {
            throw BizException.notFound("快递员不存在");
        }
        Map<String, Object> vo = toVo(c);
        vo.put("tasks", tasksOf(id));
        return vo;
    }

    public List<Map<String, Object>> tasksOf(String courierId) {
        List<CourierTask> tasks = taskMapper.selectList(Wrappers.<CourierTask>lambdaQuery()
                .eq(CourierTask::getCourierId, courierId)
                .orderByDesc(CourierTask::getCreatedAt));
        List<Map<String, Object>> list = new ArrayList<>();
        for (CourierTask t : tasks) {
            list.add(taskVo(t));
        }
        return list;
    }

    public Map<String, Object> taskVo(CourierTask t) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.getId());
        m.put("taskNo", t.getTaskNo());
        m.put("orderId", t.getOrderId());
        m.put("courierId", t.getCourierId());
        m.put("vehicleId", t.getVehicleId());
        m.put("routeId", t.getRouteId());
        m.put("status", t.getStatus());
        m.put("fromAddress", t.getFromAddress());
        m.put("toAddress", t.getToAddress());
        m.put("appointTime", t.getAppointTime());
        m.put("startedAt", t.getStartedAt());
        m.put("signedAt", t.getSignedAt());
        m.put("createdAt", t.getCreatedAt());
        LogisticsOrder order = orderMapper.selectById(t.getOrderId());
        if (order != null) {
            m.put("goodsName", order.getGoodsName());
            m.put("tempZone", order.getTempZone());
            m.put("urgency", order.getUrgency());
            m.put("receiverName", order.getReceiverName());
            m.put("receiverPhone", maskPhone(order.getReceiverPhone()));
            m.put("trackingNo", order.getTrackingNo());
        }
        return m;
    }

    /** 我的配送任务（快递员登录） */
    public List<Map<String, Object>> myTasks() {
        CourierInfo me = currentCourier();
        if (me == null) {
            throw BizException.forbidden("当前账号未绑定快递员档案");
        }
        return tasksOf(me.getId());
    }

    public Map<String, Object> myStats() {
        CourierInfo me = currentCourier();
        if (me == null) {
            throw BizException.forbidden("当前账号未绑定快递员档案");
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("courier", toVo(me));
        List<CourierTask> tasks = taskMapper.selectList(Wrappers.<CourierTask>lambdaQuery()
                .eq(CourierTask::getCourierId, me.getId()));
        long delivering = tasks.stream().filter(t -> "配送中".equals(t.getStatus())).count();
        long waiting = tasks.stream().filter(t -> "待执行".equals(t.getStatus())).count();
        long signed = tasks.stream().filter(t -> "已签收".equals(t.getStatus())).count();
        data.put("delivering", delivering);
        data.put("waiting", waiting);
        data.put("signed", signed);
        data.put("total", tasks.size());
        return data;
    }

    private CourierInfo currentCourier() {
        return courierMapper.selectOne(Wrappers.<CourierInfo>lambdaQuery()
                .eq(CourierInfo::getUserId, SecurityUtils.currentUserId()).last("limit 1"));
    }

    @Transactional
    public CourierInfo create(Map<String, Object> body) {
        CourierInfo c = new CourierInfo();
        Long count = courierMapper.selectCount(null);
        c.setId("C-" + String.format("%02d", (count == null ? 0 : count) + 1));
        c.setWorkNo(str(body.get("workNo"), "YF" + (1000 + (count == null ? 0 : count) + 1)));
        c.setName(str(body.get("name"), "未命名"));
        c.setPhone(str(body.get("phone"), "139-0000-0000"));
        c.setArea(str(body.get("area"), null));
        c.setVehicleId(str(body.get("vehicleId"), null));
        c.setStatus(str(body.get("status"), "待命"));
        c.setTodayCount(0);
        c.setFinished(0);
        c.setRating(BigDecimal.valueOf(5.0));
        c.setJoinedAt(java.time.LocalDate.now());
        courierMapper.insert(c);
        return c;
    }

    @Transactional
    public CourierInfo update(String id, Map<String, Object> body) {
        CourierInfo c = courierMapper.selectById(id);
        if (c == null) {
            throw BizException.notFound("快递员不存在");
        }
        if (body.get("name") != null) c.setName(str(body.get("name"), c.getName()));
        if (body.get("phone") != null) c.setPhone(str(body.get("phone"), c.getPhone()));
        if (body.get("area") != null) c.setArea(str(body.get("area"), c.getArea()));
        if (body.get("vehicleId") != null) c.setVehicleId(str(body.get("vehicleId"), c.getVehicleId()));
        if (body.get("status") != null) c.setStatus(str(body.get("status"), c.getStatus()));
        if (body.get("note") != null) c.setNote(str(body.get("note"), c.getNote()));
        courierMapper.updateById(c);
        return c;
    }

    @Transactional
    public void delete(String id) {
        Long running = taskMapper.selectCount(Wrappers.<CourierTask>lambdaQuery()
                .eq(CourierTask::getCourierId, id)
                .in(CourierTask::getStatus, List.of("待执行", "配送中")));
        if (running != null && running > 0) {
            throw new BizException("该快递员仍有未完成的配送任务，无法删除");
        }
        courierMapper.deleteById(id);
    }

    // ---------------- 任务 ----------------

    @Transactional
    public CourierTask createTask(String orderId, String courierId, String vehicleId, String routeId) {
        LogisticsOrder order = orderMapper.selectById(orderId);
        if (order == null) {
            throw BizException.notFound("订单不存在: " + orderId);
        }
        if (OrderStatus.SIGNED.equals(order.getStatus()) || OrderStatus.CANCELLED.equals(order.getStatus())) {
            throw new BizException("已签收/已取消订单不能创建配送任务");
        }
        Long count = taskMapper.selectCount(null);
        CourierTask t = new CourierTask();
        t.setId("TK" + LocalDateTime.now().format(ID_TIME).substring(2) + "-" + String.format("%02d", (count == null ? 0 : count) + 1));
        t.setTaskNo("TASK" + System.currentTimeMillis());
        t.setOrderId(orderId);
        t.setCourierId(courierId);
        t.setVehicleId(vehicleId);
        t.setRouteId(routeId);
        t.setStatus(courierId == null ? "待分配" : "待执行");
        t.setFromAddress(order.getFromAddress());
        t.setToAddress(order.getToAddress());
        t.setAppointTime(order.getAppointTime());
        t.setCreatedAt(LocalDateTime.now());
        t.setUpdatedAt(LocalDateTime.now());
        taskMapper.insert(t);

        order.setCourierId(courierId);
        if (vehicleId != null) {
            order.setVehicleId(vehicleId);
        }
        order.setDeliveryStatus(courierId == null ? "未分配" : "已排车");
        order.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(order);
        return t;
    }

    @Transactional
    public Map<String, Object> updateTaskStatus(String taskId, String status, String remark) {
        CourierTask task = taskMapper.selectById(taskId);
        if (task == null) {
            throw BizException.notFound("配送任务不存在");
        }
        CourierInfo me = currentCourier();
        boolean isAdmin = SecurityUtils.isAdmin();
        if (!isAdmin) {
            if (me == null || !me.getId().equals(task.getCourierId())) {
                throw BizException.forbidden("只能操作本人的配送任务");
            }
        }

        LogisticsOrder order = orderMapper.selectById(task.getOrderId());
        switch (status) {
            case "配送中" -> {
                if ("已签收".equals(task.getStatus())) {
                    throw new BizException("任务已签收，不能重新开始配送");
                }
                task.setStatus("配送中");
                task.setStartedAt(LocalDateTime.now());
                if (order != null) {
                    order.setStatus(OrderStatus.SHIPPING);
                    order.setDeliveryStatus("配送中");
                    order.setUpdateTime(LocalDateTime.now());
                    orderMapper.updateById(order);
                    orderService.addTracking(order, "派送中", remark != null ? remark : "快递员已取件，正在派送",
                            "deliver", "派送中", "shipping");
                }
                if (me != null) {
                    me.setStatus("配送中");
                    courierMapper.updateById(me);
                }
            }
            case "已签收" -> {
                if ("已签收".equals(task.getStatus())) {
                    throw new BizException("任务已签收");
                }
                task.setStatus("已签收");
                task.setSignedAt(LocalDateTime.now());
                if (order != null) {
                    order.setStatus(OrderStatus.SIGNED);
                    order.setDeliveryStatus("已送达");
                    order.setSignedAt(LocalDateTime.now());
                    order.setUpdateTime(LocalDateTime.now());
                    orderMapper.updateById(order);
                    orderService.addTracking(order, "已签收", remark != null ? remark : "客户已签收", "sign",
                            OrderStatus.SIGNED, "delivered");

                    Receipt receipt = new Receipt();
                    Long rc = receiptMapper.selectCount(null);
                    receipt.setId("RC-" + String.format("%02d", (rc == null ? 0 : rc) + 1));
                    receipt.setOrderId(order.getId());
                    receipt.setTrackingNo(order.getTrackingNo());
                    receipt.setCustomer(order.getCustomerName());
                    receipt.setGoodsName(order.getGoodsName());
                    receipt.setQuantity(order.getQuantity());
                    receipt.setSignedAt(LocalDateTime.now());
                    receipt.setSigner(order.getReceiverName());
                    receipt.setStatus("已签收");
                    receiptMapper.insert(receipt);
                }
                if (me != null) {
                    me.setStatus("待命");
                    me.setFinished((me.getFinished() == null ? 0 : me.getFinished()) + 1);
                    courierMapper.updateById(me);
                }
            }
            case "已取消" -> {
                if ("已签收".equals(task.getStatus())) {
                    throw new BizException("已签收任务不能取消");
                }
                task.setStatus("已取消");
            }
            case "待执行" -> task.setStatus("待执行");
            default -> throw new BizException("不支持的任务状态: " + status);
        }
        task.setRemark(remark != null ? remark : task.getRemark());
        task.setUpdatedAt(LocalDateTime.now());
        taskMapper.updateById(task);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("task", taskVo(task));
        return data;
    }

    private String maskPhone(String phone) {
        if (phone == null || phone.length() < 7) {
            return phone;
        }
        return phone.substring(0, phone.length() - 8) + "****" + phone.substring(phone.length() - 4);
    }

    private String str(Object o, String def) {
        return o == null ? def : String.valueOf(o);
    }
}
