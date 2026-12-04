package com.logistics.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.logistics.common.BizException;
import com.logistics.dto.VehicleDto;
import com.logistics.entity.TransportVehicle;
import com.logistics.entity.VehicleModel;
import com.logistics.mapper.TransportVehicleMapper;
import com.logistics.mapper.VehicleModelMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/**
 * 智能选车：硬性约束过滤 + 多维度评分 + 破损风险评估
 * <p>
 * 评分权重（可在 system_config 中调整）：安全适配 40% / 时效 25% / 成本 20% / 可用性 15%
 * 破损风险算法与前端 utils/selectCar.ts 保持同一口径。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VehicleService {

    private final VehicleModelMapper modelMapper;
    private final TransportVehicleMapper fleetMapper;

    private static final Map<String, Integer> FRAGILITY_SCORE = Map.of(
            "normal", 0, "low", 1, "mid", 2, "high", 3, "extreme", 4);

    private static final Map<String, Integer> PROTECT_DEDUCT = Map.of(
            "shock", 6, "moisture", 3, "tilt", 3, "temp", 4, "space", 5, "careful", 3);

    private static final Map<String, Integer> DISTANCE = buildDistance();

    private static Map<String, Integer> buildDistance() {
        Map<String, Integer> m = new HashMap<>();
        m.put("成都市-北京市", 1810);
        m.put("成都市-上海市", 1960);
        m.put("成都市-广州市", 1550);
        m.put("成都市-深圳市", 1690);
        m.put("成都市-杭州市", 1780);
        m.put("成都市-武汉市", 1180);
        m.put("成都市-西安市", 710);
        m.put("成都市-重庆市", 310);
        m.put("成都市-昆明市", 860);
        m.put("成都市-沈阳市", 2400);
        m.put("成都市-乌鲁木齐市", 3050);
        m.put("重庆市-北京市", 1750);
        m.put("重庆市-上海市", 1700);
        m.put("重庆市-广州市", 1450);
        m.put("西安市-北京市", 1080);
        m.put("上海市-杭州市", 180);
        m.put("广州市-深圳市", 140);
        return m;
    }

    public List<VehicleModel> listModels() {
        return modelMapper.selectList(Wrappers.<VehicleModel>lambdaQuery()
                .eq(VehicleModel::getEnabled, 1)
                .orderByAsc(VehicleModel::getPriceStart));
    }

    public VehicleModel getModel(String key) {
        VehicleModel m = modelMapper.selectById(key);
        if (m == null) {
            throw BizException.notFound("车型不存在: " + key);
        }
        return m;
    }

    // ---------------- 核心：推荐 ----------------

    public Map<String, Object> recommend(VehicleDto.RecommendRequest req) {
        List<VehicleModel> models = listModels();
        if (models.isEmpty()) {
            throw new BizException("系统未配置可用车型");
        }

        double weightKg = req.getWeightKg().doubleValue();
        double volumeL = resolveVolumeLiter(req);
        double volumeM3 = volumeL / 1000.0;
        String fragility = req.getFragility() == null ? "normal" : req.getFragility();
        boolean safeMode = Boolean.TRUE.equals(req.getSafeMode());
        boolean needCold = Boolean.TRUE.equals(req.getNeedCold()) || "fresh".equals(req.getCargoType());
        List<String> protection = req.getProtection() == null ? List.of() : req.getProtection();
        double hoursBase = estimateHours(req.getFrom(), req.getTo());

        String recommendedKey = pickKey(req.getCargoType(), fragility, weightKg, safeMode);

        List<Map<String, Object>> candidates = new ArrayList<>();
        Map<String, Object> recommended = null;

        // 先算风险与价格，用于归一化
        Map<String, Double> riskMap = new HashMap<>();
        Map<String, Double> priceMap = new HashMap<>();
        Map<String, Double> hourMap = new HashMap<>();
        for (VehicleModel vm : models) {
            riskMap.put(vm.getVehicleKey(), calcRisk(req, vm, weightKg, volumeL, fragility, safeMode, protection, needCold));
            hourMap.put(vm.getVehicleKey(), hours(vm, hoursBase));
            priceMap.put(vm.getVehicleKey(), price(req, vm, hourMap.get(vm.getVehicleKey()), protection));
        }
        double maxPrice = priceMap.values().stream().mapToDouble(Double::doubleValue).max().orElse(1);
        double maxHour = hourMap.values().stream().mapToDouble(Double::doubleValue).max().orElse(1);

        for (VehicleModel vm : models) {
            Map<String, Object> item = new LinkedHashMap<>();
            String reject = hardConstraintReject(vm, weightKg, volumeL, fragility, needCold);
            double risk = riskMap.get(vm.getVehicleKey());
            double price = priceMap.get(vm.getVehicleKey());
            double hours = hourMap.get(vm.getVehicleKey());
            boolean available = isAvailable(vm.getVehicleKey());

            double safetyScore = Math.max(0, 100 - risk);
            double timeScore = maxHour <= 0 ? 100 : 100 - (hours / maxHour) * 60;
            double costScore = maxPrice <= 0 ? 100 : 100 - (price / maxPrice) * 70;
            double availScore = available ? 100 : 40;
            double matchScore = 0.40 * safetyScore + 0.25 * timeScore + 0.20 * costScore + 0.15 * availScore;

            item.put("vehicleKey", vm.getVehicleKey());
            item.put("name", vm.getName());
            item.put("emoji", vm.getEmoji());
            item.put("loadTon", vm.getLoadTon());
            item.put("spaceM3", vm.getSpaceM3());
            item.put("safetyStars", vm.getSafetyStars());
            item.put("shockLevel", vm.getShockLevel());
            item.put("independentCabin", vm.getIndependentCabin());
            item.put("refrigerated", vm.getRefrigerated());
            item.put("tempRange", vm.getTempRange());
            item.put("special", vm.getSpecial());
            item.put("description", vm.getDescription());
            item.put("badge", vm.getBadge());
            item.put("price", Math.round(price));
            item.put("estimatedHours", Math.round(hours));
            item.put("riskScore", Math.round(risk));
            item.put("riskLevel", riskLevel(risk));
            item.put("matchScore", Math.round(matchScore * 10) / 10.0);
            item.put("available", available);
            item.put("feasible", reject == null);
            item.put("rejectReason", reject);
            item.put("isRecommended", vm.getVehicleKey().equals(recommendedKey));
            item.put("reasons", buildReasons(vm, req, risk, price, hours, safetyScore, costScore));
            candidates.add(item);

            if (vm.getVehicleKey().equals(recommendedKey)) {
                recommended = item;
            }
        }

        candidates.sort((a, b) -> Double.compare((double) b.get("matchScore"), (double) a.get("matchScore")));

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("recommended", recommended);
        data.put("candidates", candidates);
        data.put("weights", Map.of(
                "safety", 0.40, "time", 0.25, "cost", 0.20, "availability", 0.15));
        data.put("goodsSnapshot", Map.of(
                "cargoType", req.getCargoType(),
                "weightKg", weightKg,
                "volumeM3", Math.round(volumeM3 * 1000) / 1000.0,
                "fragility", fragility,
                "needCold", needCold,
                "safeMode", safeMode));
        data.put("route", Map.of(
                "from", req.getFrom(), "to", req.getTo(), "estimatedHours", Math.round(hoursBase)));
        data.put("ruleNote", "推荐结果由后端规则引擎实时计算：硬性约束过滤 + 安全/时效/成本/可用性加权评分");
        return data;
    }

    /** 与前端 recommendVehicle 完全一致的基础选型规则 */
    private String pickKey(String cargoType, String fragility, double weightKg, boolean safeMode) {
        String recommend;
        switch (cargoType) {
            case "fresh" -> recommend = "cold";
            case "valuable", "fragile" -> recommend = "independent";
            case "electronics" -> recommend = "normal".equals(fragility) ? "medium" : "independent";
            case "appliance" -> recommend = weightKg >= 50 ? "oversized" : "medium";
            case "furniture", "oversized" -> recommend = "oversized";
            default -> recommend = weightKg >= 50 ? "medium" : "small";
        }
        if (safeMode) {
            if ("small".equals(recommend)) {
                recommend = "medium";
            }
            if ("medium".equals(recommend) && !"normal".equals(fragility)) {
                recommend = "independent";
            }
        }
        return recommend;
    }

    /** 硬性约束：不满足则禁止推荐提交 */
    private String hardConstraintReject(VehicleModel vm, double weightKg, double volumeL,
                                        String fragility, boolean needCold) {
        if (vm.getLoadTon().doubleValue() * 1000 < weightKg) {
            return "载重不足（最大 " + vm.getLoadTon() + " 吨）";
        }
        if (vm.getSpaceM3().doubleValue() * 800 < volumeL) {
            return "容积不足（最大 " + vm.getSpaceM3() + " m³）";
        }
        if (needCold && !Integer.valueOf(1).equals(vm.getRefrigerated())) {
            return "冷链货物必须使用具备温控能力的车辆";
        }
        if ("extreme".equals(fragility) && !Integer.valueOf(1).equals(vm.getIndependentCabin())
                && !"high".equals(vm.getShockLevel())) {
            return "极易碎货物需独立货仓或高防震车辆";
        }
        return null;
    }

    /** 破损风险评分（2-99，越低越安全），口径与前端一致 */
    private double calcRisk(VehicleDto.RecommendRequest req, VehicleModel vm, double weightKg, double volumeL,
                            String fragility, boolean safeMode, List<String> protection, boolean needCold) {
        double score = 0;
        score += FRAGILITY_SCORE.getOrDefault(fragility, 0) * 10;

        double maxLoad = vm.getLoadTon().doubleValue() * 1000;
        if (weightKg > maxLoad) {
            score += 18;
        } else if (weightKg < vm.getLoadTon().doubleValue() * 200) {
            score += 2;
        } else {
            score -= 8;
        }

        double space = vm.getSpaceM3().doubleValue();
        if (volumeL > space * 800) {
            score += 14;
        } else if (volumeL > space * 500) {
            score += 6;
        } else {
            score -= 4;
        }

        boolean normalFragile = "normal".equals(fragility) || "low".equals(fragility);
        if (Integer.valueOf(1).equals(vm.getIndependentCabin())) {
            score -= 10;
        } else if (!(normalFragile && !needCold)) {
            score += 8;
        }

        if ("high".equals(vm.getShockLevel())) {
            score -= 6;
        } else if (!normalFragile) {
            score += 4;
        }

        if (needCold && !Integer.valueOf(1).equals(vm.getRefrigerated())) {
            score += 18;
        }
        if (req.getValueYuan() != null && req.getValueYuan().doubleValue() >= 10000) {
            score += 4;
        }
        for (String p : protection) {
            score -= PROTECT_DEDUCT.getOrDefault(p, 0);
        }
        if (safeMode && !Integer.valueOf(1).equals(vm.getIndependentCabin()) && !normalFragile) {
            score += 8;
        }
        return Math.max(2, Math.min(99, Math.round(score)));
    }

    private String riskLevel(double score) {
        if (score >= 35) return "high";
        if (score >= 18) return "medium";
        return "low";
    }

    private List<String> buildReasons(VehicleModel vm, VehicleDto.RecommendRequest req, double risk,
                                      double price, double hours, double safetyScore, double costScore) {
        List<String> reasons = new ArrayList<>();
        reasons.add("货物安全适配度 " + Math.round(safetyScore) + " 分，破损风险 "
                + Math.round(risk) + " 分（" + levelText(riskLevel(risk)) + "）");
        if (Integer.valueOf(1).equals(vm.getRefrigerated())) {
            reasons.add("具备温控能力（" + vm.getTempRange() + "），满足冷链运输要求");
        }
        if (Integer.valueOf(1).equals(vm.getIndependentCabin())) {
            reasons.add("独立货仓，避免与其他货物混装挤压");
        }
        if ("high".equals(vm.getShockLevel())) {
            reasons.add("高等级防震悬挂，适合易碎与高价值货物");
        }
        reasons.add("预计 " + Math.round(hours) + " 小时送达，运费约 ¥" + Math.round(price)
                + "（成本评分 " + Math.round(costScore) + "）");
        if (vm.getLoadTon().doubleValue() * 1000 >= req.getWeightKg().doubleValue()) {
            reasons.add("载重 " + vm.getLoadTon() + " 吨，满足当前 " + req.getWeightKg() + " kg 货物");
        }
        return reasons;
    }

    private String levelText(String level) {
        return switch (level) {
            case "high" -> "高风险";
            case "medium" -> "中风险";
            default -> "低风险";
        };
    }

    private double resolveVolumeLiter(VehicleDto.RecommendRequest req) {
        if (req.getLengthCm() != null && req.getWidthCm() != null && req.getHeightCm() != null) {
            return req.getLengthCm().doubleValue() * req.getWidthCm().doubleValue()
                    * req.getHeightCm().doubleValue() / 1000.0;
        }
        if (req.getVolumeM3() != null) {
            return req.getVolumeM3().doubleValue() * 1000;
        }
        return 100;
    }

    private double hours(VehicleModel vm, double baseHours) {
        double factor = "small".equals(vm.getVehicleKey()) ? 1.15 : "oversized".equals(vm.getVehicleKey()) ? 1.2 : 1.0;
        return Math.max(2, Math.round(baseHours * factor));
    }

    public double estimateHours(String from, String to) {
        if (from == null || to == null) {
            return 22;
        }
        if (from.equals(to)) {
            return 2;
        }
        Integer km = DISTANCE.get(from + "-" + to);
        if (km == null) {
            km = DISTANCE.get(to + "-" + from);
        }
        if (km == null) {
            return 22;
        }
        return Math.max(3, Math.round(km / 60.0 * 1.2));
    }

    private double price(VehicleDto.RecommendRequest req, VehicleModel vm, double hours, List<String> protection) {
        double p = vm.getPriceStart().doubleValue()
                + Math.round(req.getWeightKg().doubleValue() * 6)
                + Math.round(hours * 18)
                + protection.size() * 12;
        return p;
    }

    private boolean isAvailable(String vehicleKey) {
        Long idle = fleetMapper.selectCount(Wrappers.<TransportVehicle>lambdaQuery()
                .eq(TransportVehicle::getVehicleKey, vehicleKey)
                .eq(TransportVehicle::getStatus, "idle"));
        return idle != null && idle > 0;
    }

    // ---------------- 用户自主选车校验 ----------------

    public Map<String, Object> validateSelection(VehicleDto.SelectRequest req) {
        VehicleModel vm = getModel(req.getVehicleKey());
        double weightKg = req.getWeightKg().doubleValue();
        double volumeL = resolveVolumeLiter(req);
        String fragility = req.getFragility() == null ? "normal" : req.getFragility();
        boolean needCold = Boolean.TRUE.equals(req.getNeedCold()) || "fresh".equals(req.getCargoType());

        String reject = hardConstraintReject(vm, weightKg, volumeL, fragility, needCold);
        double hours = hours(vm, estimateHours(req.getFrom(), req.getTo()));
        double price = price(req, vm, hours, req.getProtection() == null ? List.of() : req.getProtection());
        double risk = calcRisk(req, vm, weightKg, volumeL, fragility,
                Boolean.TRUE.equals(req.getSafeMode()), req.getProtection() == null ? List.of() : req.getProtection(), needCold);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("vehicleKey", vm.getVehicleKey());
        data.put("name", vm.getName());
        data.put("allowed", reject == null);
        data.put("rejectReason", reject);
        data.put("price", Math.round(price));
        data.put("estimatedHours", Math.round(hours));
        data.put("riskScore", Math.round(risk));
        data.put("riskLevel", riskLevel(risk));
        data.put("note", "用户拥有最终选择权；系统仅对载重/容积/温控等硬性条件做拦截");
        return data;
    }

    public BigDecimal calculatePrice(String vehicleKey, double weightKg, String from, String to, int protectionCount) {
        VehicleModel vm = getModel(vehicleKey);
        double hours = hours(vm, estimateHours(from, to));
        return BigDecimal.valueOf(vm.getPriceStart().doubleValue() + Math.round(weightKg * 6)
                + Math.round(hours * 18) + protectionCount * 12).setScale(2, RoundingMode.HALF_UP);
    }
}
