package com.logistics.service;

import com.logistics.common.BizException;
import com.logistics.dto.OrderDto;
import com.logistics.dto.VehicleDto;
import com.logistics.entity.LogisticsOrder;
import com.logistics.entity.TransportPlan;
import com.logistics.entity.VehicleRecommendation;
import com.logistics.mapper.VehicleRecommendationMapper;
import com.logistics.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 用户自主选车：校验硬性条件 → 保存方案 → 生成订单
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VehicleSelectService {

    private final VehicleService vehicleService;
    private final PlanService planService;
    private final OrderService orderService;
    private final VehicleRecommendationMapper recommendationMapper;

    @Transactional
    public Map<String, Object> select(VehicleDto.SelectRequest req) {
        Map<String, Object> validation = vehicleService.validateSelection(req);
        boolean allowed = Boolean.TRUE.equals(validation.get("allowed"));
        if (!allowed) {
            throw new BizException("该车辆不满足运输条件：" + validation.get("rejectReason"));
        }

        // 记录推荐/选择留痕
        VehicleRecommendation rec = new VehicleRecommendation();
        rec.setUserId(SecurityUtils.currentUserId());
        rec.setCargoType(req.getCargoType());
        rec.setWeightKg(req.getWeightKg());
        rec.setVolumeM3(req.getVolumeM3() == null ? BigDecimal.ZERO : req.getVolumeM3());
        rec.setFragility(req.getFragility());
        rec.setGoodsValue(req.getValueYuan());
        rec.setNeedCold(Boolean.TRUE.equals(req.getNeedCold()) ? 1 : 0);
        rec.setRecommendKey(req.getVehicleKey());
        rec.setScore(((Number) validation.get("riskScore")).intValue());
        rec.setRiskLevel(String.valueOf(validation.get("riskLevel")));
        rec.setAdvice("用户自主选择车辆 " + validation.get("name"));
        rec.setCreatedAt(LocalDateTime.now());
        recommendationMapper.insert(rec);

        TransportPlan plan = null;
        if (Boolean.TRUE.equals(req.getSaveAsPlan())) {
            String name = req.getPlanName() == null || req.getPlanName().isBlank()
                    ? "方案-" + req.getCargoType() + "-" + req.getVehicleKey()
                    : req.getPlanName();
            plan = planService.createFromSelection(name, req.getVehicleKey(), req.getCargoType(),
                    req.getFragility(), req.getWeightKg(), req.getFrom(), req.getTo(),
                    BigDecimal.valueOf(((Number) validation.get("price")).longValue()),
                    ((Number) validation.get("estimatedHours")).intValue(),
                    "由智能选车生成", null);
        }

        LogisticsOrder order = null;
        if (Boolean.TRUE.equals(req.getCreateOrder())) {
            OrderDto.CreateRequest or = new OrderDto.CreateRequest();
            or.setGoodsName(req.getGoodsName() == null ? req.getCargoType() : req.getGoodsName());
            or.setCategory(req.getCargoType());
            or.setWeightKg(req.getWeightKg());
            or.setVolumeM3(req.getVolumeM3());
            or.setGoodsValue(req.getValueYuan());
            or.setFragility(req.getFragility());
            or.setTempZone("fresh".equals(req.getCargoType()) ? "cold" : "normal");
            or.setFromCity(req.getFrom());
            or.setToCity(req.getTo());
            or.setVehicleKey(req.getVehicleKey());
            or.setReceiverName(req.getReceiverName());
            or.setReceiverPhone(req.getReceiverPhone());
            or.setToAddress(req.getToAddress());
            or.setRemark(req.getRemark());
            or.setEta(LocalDateTime.now().plusHours(((Number) validation.get("estimatedHours")).longValue()));
            order = orderService.create(or);

            if (plan != null) {
                plan.setOrderId(order.getId());
                plan.setPrice(order.getAmount());
            }
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("validation", validation);
        data.put("plan", plan);
        data.put("order", order);
        data.put("trackingNo", order == null ? null : order.getTrackingNo());
        return data;
    }
}
