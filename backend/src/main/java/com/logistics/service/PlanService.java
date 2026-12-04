package com.logistics.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.logistics.common.BizException;
import com.logistics.entity.TransportPlan;
import com.logistics.mapper.TransportPlanMapper;
import com.logistics.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 运输方案：仅本人可见可改（管理员除外）
 */
@Service
@RequiredArgsConstructor
public class PlanService {

    private final TransportPlanMapper planMapper;

    public List<TransportPlan> listMine() {
        return planMapper.selectList(Wrappers.<TransportPlan>lambdaQuery()
                .eq(TransportPlan::getUserId, SecurityUtils.currentUserId())
                .orderByDesc(TransportPlan::getCreateTime));
    }

    public TransportPlan get(String id) {
        TransportPlan plan = planMapper.selectById(id);
        if (plan == null) {
            throw BizException.notFound("运输方案不存在");
        }
        if (!SecurityUtils.isAdmin() && !plan.getUserId().equals(SecurityUtils.currentUserId())) {
            throw BizException.forbidden("无权查看他人的运输方案");
        }
        return plan;
    }

    @Transactional
    public TransportPlan create(Map<String, Object> body) {
        TransportPlan plan = new TransportPlan();
        plan.setId(nextId());
        plan.setUserId(SecurityUtils.currentUserId());
        plan.setName(str(body.get("name"), "未命名方案"));
        plan.setVehicleKey(str(body.get("vehicleKey"), "medium"));
        plan.setCargoType(str(body.get("cargoType"), "normal"));
        plan.setFragility(str(body.get("fragility"), "normal"));
        plan.setWeightKg(dec(body.get("weightKg")));
        plan.setFromCity(str(body.get("fromCity"), null));
        plan.setToCity(str(body.get("toCity"), null));
        plan.setPrice(dec(body.get("price")));
        plan.setEstimatedHours(body.get("estimatedHours") == null ? 0 : ((Number) body.get("estimatedHours")).intValue());
        plan.setNote(str(body.get("note"), null));
        plan.setUseCount(0);
        plan.setCreateTime(LocalDateTime.now());
        plan.setUpdateTime(LocalDateTime.now());
        planMapper.insert(plan);
        return plan;
    }

    @Transactional
    public TransportPlan createFromSelection(String name, String vehicleKey, String cargoType, String fragility,
                                             BigDecimal weightKg, String from, String to, BigDecimal price,
                                             int hours, String note, String orderId) {
        TransportPlan plan = new TransportPlan();
        plan.setId(nextId());
        plan.setUserId(SecurityUtils.currentUserId());
        plan.setName(name);
        plan.setVehicleKey(vehicleKey);
        plan.setCargoType(cargoType);
        plan.setFragility(fragility);
        plan.setWeightKg(weightKg);
        plan.setFromCity(from);
        plan.setToCity(to);
        plan.setPrice(price);
        plan.setEstimatedHours(hours);
        plan.setNote(note);
        plan.setOrderId(orderId);
        plan.setUseCount(0);
        plan.setCreateTime(LocalDateTime.now());
        plan.setUpdateTime(LocalDateTime.now());
        planMapper.insert(plan);
        return plan;
    }

    @Transactional
    public TransportPlan update(String id, Map<String, Object> body) {
        TransportPlan plan = get(id);
        if (body.get("name") != null) plan.setName(str(body.get("name"), plan.getName()));
        if (body.get("vehicleKey") != null) plan.setVehicleKey(str(body.get("vehicleKey"), plan.getVehicleKey()));
        if (body.get("cargoType") != null) plan.setCargoType(str(body.get("cargoType"), plan.getCargoType()));
        if (body.get("fragility") != null) plan.setFragility(str(body.get("fragility"), plan.getFragility()));
        if (body.get("weightKg") != null) plan.setWeightKg(dec(body.get("weightKg")));
        if (body.get("note") != null) plan.setNote(str(body.get("note"), plan.getNote()));
        plan.setUpdateTime(LocalDateTime.now());
        planMapper.updateById(plan);
        return plan;
    }

    @Transactional
    public void delete(String id) {
        TransportPlan plan = get(id);
        if (!SecurityUtils.isAdmin() && !plan.getUserId().equals(SecurityUtils.currentUserId())) {
            throw BizException.forbidden("无权删除他人的运输方案");
        }
        planMapper.deleteById(id);
    }

    /** 再次使用：使用次数 +1，返回方案快照 */
    @Transactional
    public Map<String, Object> use(String id) {
        TransportPlan plan = get(id);
        plan.setUseCount((plan.getUseCount() == null ? 0 : plan.getUseCount()) + 1);
        plan.setUpdateTime(LocalDateTime.now());
        planMapper.updateById(plan);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("plan", plan);
        data.put("useCount", plan.getUseCount());
        data.put("note", "已载入方案参数，可在智能选车页继续编辑后下单");
        return data;
    }

    private String nextId() {
        Long count = planMapper.selectCount(Wrappers.<TransportPlan>lambdaQuery()
                .eq(TransportPlan::getUserId, SecurityUtils.currentUserId()));
        return "PL-" + String.format("%03d", (count == null ? 0 : count) + 1);
    }

    private String str(Object o, String def) {
        return o == null ? def : String.valueOf(o);
    }

    private BigDecimal dec(Object o) {
        if (o == null) {
            return BigDecimal.ZERO;
        }
        if (o instanceof Number n) {
            return BigDecimal.valueOf(n.doubleValue());
        }
        try {
            return new BigDecimal(String.valueOf(o));
        } catch (Exception e) {
            return BigDecimal.ZERO;
        }
    }
}
