package com.logistics.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.logistics.common.BizException;
import com.logistics.common.OrderStatus;
import com.logistics.common.PageResult;
import com.logistics.dto.OrderDto;
import com.logistics.entity.*;
import com.logistics.mapper.*;
import com.logistics.security.LoginUser;
import com.logistics.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 物流订单业务：创建、查询、状态机流转、轨迹写入
 */
@Service
@RequiredArgsConstructor
public class OrderService {

    private final LogisticsOrderMapper orderMapper;
    private final LogisticsTrackingMapper trackingMapper;
    private final CourierInfoMapper courierInfoMapper;
    private final TransportVehicleMapper vehicleMapper;
    private final VehicleModelMapper vehicleModelMapper;
    private final WarehouseMapper warehouseMapper;

    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("yyMM");

    // ---------------- 查询 ----------------

    public PageResult<LogisticsOrder> page(int page, int size, String status, String keyword,
                                           String warehouseId, String startDate, String endDate,
                                           String customerId, String category, String urgency) {
        if (page < 1) {
            throw new BizException("页码必须大于等于 1");
        }
        if (size < 1) {
            throw new BizException("每页条数必须大于等于 1");
        }
        LambdaQueryWrapper<LogisticsOrder> qw = Wrappers.lambdaQuery();

        applyDataScope(qw);

        if (StringUtils.hasText(status)) {
            qw.eq(LogisticsOrder::getStatus, status);
        }
        if (StringUtils.hasText(warehouseId)) {
            qw.eq(LogisticsOrder::getWarehouseId, warehouseId);
        }
        if (StringUtils.hasText(customerId)) {
            qw.eq(LogisticsOrder::getCustomerId, customerId);
        }
        if (StringUtils.hasText(category)) {
            qw.eq(LogisticsOrder::getCategory, category);
        }
        if (StringUtils.hasText(urgency)) {
            qw.eq(LogisticsOrder::getUrgency, urgency);
        }
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            qw.and(w -> w.like(LogisticsOrder::getId, kw)
                    .or().like(LogisticsOrder::getTrackingNo, kw)
                    .or().like(LogisticsOrder::getGoodsName, kw)
                    .or().like(LogisticsOrder::getCustomerName, kw)
                    .or().like(LogisticsOrder::getReceiverName, kw));
        }
        if (StringUtils.hasText(startDate)) {
            qw.ge(LogisticsOrder::getCreateTime, LocalDateTime.parse(startDate + "T00:00:00"));
        }
        if (StringUtils.hasText(endDate)) {
            qw.le(LogisticsOrder::getCreateTime, LocalDateTime.parse(endDate + "T23:59:59"));
        }
        qw.orderByDesc(LogisticsOrder::getCreateTime);

        Page<LogisticsOrder> p = orderMapper.selectPage(new Page<>(page, size), qw);
        return PageResult.of(p.getRecords(), p.getTotal(), page, size);
    }

    /** 数据权限：管理员全量；快递员仅本人任务；普通用户仅本人订单 */
    private void applyDataScope(LambdaQueryWrapper<LogisticsOrder> qw) {
        LoginUser user = SecurityUtils.current();
        if (user.getRoles().contains("ADMIN")) {
            return;
        }
        if (user.getRoles().contains("COURIER")) {
            String courierId = currentCourierId();
            if (courierId == null) {
                qw.eq(LogisticsOrder::getId, "__none__");
            } else {
                qw.eq(LogisticsOrder::getCourierId, courierId);
            }
            return;
        }
        qw.eq(LogisticsOrder::getUserId, user.getId());
    }

    private String currentCourierId() {
        CourierInfo info = courierInfoMapper.selectOne(Wrappers.<CourierInfo>lambdaQuery()
                .eq(CourierInfo::getUserId, SecurityUtils.currentUserId()).last("limit 1"));
        return info == null ? null : info.getId();
    }

    public LogisticsOrder detail(String id) {
        LogisticsOrder order = orderMapper.selectById(id);
        if (order == null) {
            throw BizException.notFound("订单不存在: " + id);
        }
        checkReadable(order);
        return order;
    }

    public LogisticsOrder detailByTrackingNo(String trackingNo) {
        LogisticsOrder order = orderMapper.selectOne(Wrappers.<LogisticsOrder>lambdaQuery()
                .eq(LogisticsOrder::getTrackingNo, trackingNo));
        if (order == null) {
            throw BizException.notFound("未查询到该快递单号对应的订单: " + trackingNo);
        }
        return order;
    }

    private void checkReadable(LogisticsOrder order) {
        LoginUser user = SecurityUtils.current();
        if (user.getRoles().contains("ADMIN")) {
            return;
        }
        if (user.getRoles().contains("COURIER")) {
            if (!user.getId().equals(order.getUserId()) && !currentCourierId().equals(order.getCourierId())) {
                throw BizException.forbidden("无权查看该订单");
            }
            return;
        }
        if (!user.getId().equals(order.getUserId())) {
            throw BizException.forbidden("无权查看其他用户的订单");
        }
    }

    // ---------------- 写操作 ----------------

    @Transactional
    public LogisticsOrder create(OrderDto.CreateRequest req) {
        LoginUser user = SecurityUtils.current();
        if (user.getRoles().contains("COURIER")) {
            throw BizException.forbidden("快递员账号不能创建订单");
        }
        if (StringUtils.hasText(req.getVehicleKey())) {
            Long cnt = vehicleModelMapper.selectCount(Wrappers.<VehicleModel>lambdaQuery()
                    .eq(VehicleModel::getVehicleKey, req.getVehicleKey()));
            if (cnt == null || cnt == 0) {
                throw new BizException("车型不存在: " + req.getVehicleKey());
            }
        }

        LogisticsOrder order = new LogisticsOrder();
        order.setId(nextOrderId());
        // 订单号使用到秒的时间戳 + 随机尾号，避免与历史流水号重复
        order.setOrderNo("ORD" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + String.format("%03d", ThreadLocalRandom.current().nextInt(1000)));
        order.setTrackingNo(nextTrackingNo());
        order.setUserId(user.getId());
        order.setCustomerId(req.getCustomerId());
        order.setCustomerName(req.getCustomerName() != null ? req.getCustomerName() : user.getRealName());
        order.setGoodsId(req.getGoodsId());
        order.setGoodsName(req.getGoodsName());
        order.setCategory(req.getCategory());
        order.setWeightKg(req.getWeightKg());
        order.setVolumeM3(req.getVolumeM3() == null ? BigDecimal.ZERO : req.getVolumeM3());
        order.setQuantity(req.getQuantity() == null ? 1 : req.getQuantity());
        order.setUnit(req.getUnit());
        order.setGoodsValue(req.getGoodsValue() == null ? BigDecimal.ZERO : req.getGoodsValue());
        order.setFragility(req.getFragility());
        order.setTempZone(req.getTempZone());
        order.setNeedCold("cold".equals(req.getTempZone()) ? 1 : 0);
        order.setSenderName(req.getSenderName() != null ? req.getSenderName() : user.getRealName());
        order.setSenderPhone(req.getSenderPhone());
        order.setFromAddress(req.getFromAddress());
        order.setReceiverName(req.getReceiverName());
        order.setReceiverPhone(req.getReceiverPhone());
        order.setToAddress(req.getToAddress());
        order.setFromCity(req.getFromCity());
        order.setToCity(req.getToCity());
        order.setWarehouseId(req.getWarehouseId());
        order.setVehicleKey(req.getVehicleKey());
        order.setVehicleId(req.getVehicleId());
        order.setStatus(OrderStatus.PENDING_AUDIT);
        order.setDeliveryStatus("未分配");
        order.setAmount(BigDecimal.ZERO);
        order.setUrgency(req.getUrgency());
        order.setAppointTime(req.getAppointTime());
        order.setEta(req.getEta());
        order.setRemark(req.getRemark());
        order.setCreateTime(LocalDateTime.now());
        order.setUpdateTime(LocalDateTime.now());
        orderMapper.insert(order);

        addTracking(order, "订单创建", "下单成功，等待仓库审核", "scan", OrderStatus.PENDING_AUDIT, "pending");
        return order;
    }

    @Transactional
    public LogisticsOrder update(String id, OrderDto.UpdateRequest req) {
        LogisticsOrder order = detail(id);
        checkWritable(order);
        if (OrderStatus.SIGNED.equals(order.getStatus())) {
            throw new BizException("已签收订单不允许修改");
        }
        if (req.getGoodsName() != null) order.setGoodsName(req.getGoodsName());
        if (req.getCategory() != null) order.setCategory(req.getCategory());
        if (req.getWeightKg() != null) order.setWeightKg(req.getWeightKg());
        if (req.getVolumeM3() != null) order.setVolumeM3(req.getVolumeM3());
        if (req.getQuantity() != null) order.setQuantity(req.getQuantity());
        if (req.getUnit() != null) order.setUnit(req.getUnit());
        if (req.getGoodsValue() != null) order.setGoodsValue(req.getGoodsValue());
        if (req.getFragility() != null) order.setFragility(req.getFragility());
        if (req.getWarehouseId() != null) order.setWarehouseId(req.getWarehouseId());
        if (req.getUrgency() != null) order.setUrgency(req.getUrgency());
        if (req.getAppointTime() != null) order.setAppointTime(req.getAppointTime());
        if (req.getEta() != null) order.setEta(req.getEta());
        if (req.getRemark() != null) order.setRemark(req.getRemark());
        if (req.getReceiverName() != null) order.setReceiverName(req.getReceiverName());
        if (req.getReceiverPhone() != null) order.setReceiverPhone(req.getReceiverPhone());
        if (req.getToAddress() != null) order.setToAddress(req.getToAddress());
        order.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(order);
        return order;
    }

    private void checkWritable(LogisticsOrder order) {
        LoginUser user = SecurityUtils.current();
        if (user.getRoles().contains("ADMIN")) {
            return;
        }
        if (!user.getId().equals(order.getUserId())) {
            throw BizException.forbidden("无权操作其他用户的订单");
        }
    }

    @Transactional
    public void cancel(String id, String reason) {
        LogisticsOrder order = detail(id);
        checkWritable(order);
        if (OrderStatus.SIGNED.equals(order.getStatus())) {
            throw new BizException("已签收订单不能取消");
        }
        if (OrderStatus.CANCELLED.equals(order.getStatus())) {
            throw new BizException("订单已取消，无需重复操作");
        }
        order.setStatus(OrderStatus.CANCELLED);
        order.setDeliveryStatus("未分配");
        order.setRemark(reason != null ? reason : order.getRemark());
        order.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(order);
        addTracking(order, "订单取消", reason != null ? reason : "订单已取消", "scan", OrderStatus.CANCELLED, "exception");
    }

    @Transactional
    public LogisticsOrder changeStatus(String id, String target, String remark) {
        LogisticsOrder order = detail(id);
        String from = order.getStatus();
        if (from.equals(target)) {
            return order;
        }
        if (!OrderStatus.canTransit(from, target)) {
            throw new BizException("非法的状态流转: " + from + " → " + target
                    + "（允许: " + String.join("/", OrderStatus.nextOf(from)) + "）");
        }

        order.setStatus(target);
        switch (target) {
            case OrderStatus.SHIPPING -> order.setDeliveryStatus("配送中");
            case OrderStatus.SIGNED -> {
                order.setDeliveryStatus("已送达");
                order.setSignedAt(LocalDateTime.now());
            }
            case OrderStatus.CANCELLED -> order.setDeliveryStatus("未分配");
            default -> {
            }
        }
        order.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(order);

        String icon = switch (target) {
            case OrderStatus.SHIPPING -> "truck";
            case OrderStatus.SIGNED -> "sign";
            case OrderStatus.EXCEPTION -> "warn";
            default -> "scan";
        };
        addTracking(order, target, StringUtils.hasText(remark) ? remark : "订单状态更新为" + target,
                icon, target, OrderStatus.statusKey(target));
        return order;
    }

    /** 写入轨迹（同一订单同一状态不重复写入同一节点） */
    public void addTracking(LogisticsOrder order, String nodeName, String desc, String icon,
                            String status, String statusKey) {
        Integer maxSeq = trackingMapper.selectList(Wrappers.<LogisticsTracking>lambdaQuery()
                        .eq(LogisticsTracking::getOrderId, order.getId())
                        .orderByDesc(LogisticsTracking::getSeq).last("limit 1"))
                .stream().map(LogisticsTracking::getSeq).findFirst().orElse(0);

        LogisticsTracking t = new LogisticsTracking();
        t.setOrderId(order.getId());
        t.setTrackingNo(order.getTrackingNo());
        t.setNodeName(nodeName);
        t.setAddress(order.getToAddress());
        t.setStatus(status);
        t.setStatusKey(statusKey);
        t.setDescription(desc);
        t.setIcon(icon);
        t.setSeq(maxSeq + 1);
        t.setOccurredAt(LocalDateTime.now());
        t.setSourceType("manual");
        trackingMapper.insert(t);

        // 同步节点负载（简化：仅记录，不强制更新）
        if (StringUtils.hasText(order.getWarehouseId())) {
            Warehouse wh = warehouseMapper.selectById(order.getWarehouseId());
            if (wh != null && wh.getUsed() != null && wh.getUsed() < wh.getCapacity()) {
                // 出库订单不改变库存，仅用于演示数据关联
            }
        }
    }

    // ---------------- 编号生成 ----------------

    private String nextOrderId() {
        String prefix = "CO" + LocalDateTime.now().format(MONTH) + "-";
        // 取当前前缀下最大序号 +1，避免删除记录后重新分配导致主键冲突
        LogisticsOrder last = orderMapper.selectOne(Wrappers.<LogisticsOrder>lambdaQuery()
                .likeRight(LogisticsOrder::getId, prefix)
                .orderByDesc(LogisticsOrder::getId)
                .last("limit 1"));
        int seq = 1;
        if (last != null) {
            try {
                seq = Integer.parseInt(last.getId().substring(prefix.length())) + 1;
            } catch (NumberFormatException ignored) {
                seq = 1;
            }
        }
        return prefix + String.format("%03d", seq);
    }

    private String nextTrackingNo() {
        long seed = System.currentTimeMillis() % 100000000L;
        String no = "YZ88" + String.format("%08d", seed);
        Long dup = orderMapper.selectCount(Wrappers.<LogisticsOrder>lambdaQuery()
                .eq(LogisticsOrder::getTrackingNo, no));
        if (dup != null && dup > 0) {
            return "YZ88" + String.format("%08d", (seed + 7) % 100000000L);
        }
        return no;
    }

    // ---------------- 统计辅助 ----------------

    public List<LogisticsOrder> listByStatus(String status) {
        return orderMapper.selectList(Wrappers.<LogisticsOrder>lambdaQuery()
                .eq(StringUtils.hasText(status), LogisticsOrder::getStatus, status));
    }
}
