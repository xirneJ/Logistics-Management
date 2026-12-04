package com.logistics.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.logistics.entity.*;
import com.logistics.mapper.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * AI 物流助手：第一阶段基于规则 + 真实业务数据查询
 * 所有回答都来自数据库，不编造订单、位置与推荐结果。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AssistantService {

    private final LogisticsOrderMapper orderMapper;
    private final LogisticsTrackingMapper trackingMapper;
    private final LogisticsExceptionMapper exceptionMapper;
    private final VehicleModelMapper vehicleModelMapper;
    private final TransportPlanMapper planMapper;

    @Value("${logistics.ai.mode:rule}")
    private String aiMode;

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public Map<String, Object> chat(String question, String trackingNo, Long userId) {
        String q = question == null ? "" : question.trim();
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("mode", aiMode);
        resp.put("question", q);

        String answer;
        List<String> suggestions = new ArrayList<>();
        List<Map<String, Object>> refs = new ArrayList<>();

        if (q.isEmpty()) {
            answer = "请输入您的问题，例如：我的快递到哪里了？";
        } else if (containsAny(q, "到哪里", "到哪", "在哪", "位置", "轨迹", "物流信息")) {
            answer = answerTracking(trackingNo, userId, refs);
        } else if (containsAny(q, "什么时候", "多久", "预计", "几天", "时效")) {
            answer = answerEta(trackingNo, userId, refs);
        } else if (containsAny(q, "为什么推荐", "推荐理由", "为什么选", "推荐这辆")) {
            answer = answerRecommendReason(refs);
        } else if (containsAny(q, "破损", "损坏", "易碎", "降低风险")) {
            answer = answerRisk(refs);
        } else if (containsAny(q, "异常", "报警", "告警", "问题件")) {
            answer = answerExceptions(refs, suggestions);
        } else if (containsAny(q, "延迟", "晚点", "延误")) {
            answer = answerDelay(suggestions);
        } else if (containsAny(q, "区别", "车型", "什么车", "车辆")) {
            answer = answerVehicles(refs);
        } else if (containsAny(q, "方案", "怎么选", "如何选择")) {
            answer = answerPlan(userId, refs, suggestions);
        } else {
            answer = "我是银犁冷链智脑助手，可以回答：订单到哪了、预计送达时间、推荐车辆理由、"
                    + "破损风险控制、当前异常、延迟处理、车型区别与运输方案建议。请换一种问法，或在"
                    + "「订单追踪」页输入具体单号后再次询问。";
        }

        resp.put("answer", answer);
        resp.put("suggestions", suggestions);
        resp.put("dataRefs", refs);
        resp.put("timestamp", TIME.format(java.time.LocalDateTime.now()));
        return resp;
    }

    private boolean containsAny(String q, String... keys) {
        for (String k : keys) {
            if (q.contains(k)) {
                return true;
            }
        }
        return false;
    }

    private LogisticsOrder findOrder(String trackingNo, Long userId) {
        if (trackingNo != null && !trackingNo.isBlank()) {
            LogisticsOrder o = orderMapper.selectOne(Wrappers.<LogisticsOrder>lambdaQuery()
                    .eq(LogisticsOrder::getTrackingNo, trackingNo.trim()));
            if (o != null) {
                return o;
            }
        }
        if (userId == null) {
            return null;
        }
        return orderMapper.selectOne(Wrappers.<LogisticsOrder>lambdaQuery()
                .eq(LogisticsOrder::getUserId, userId)
                .orderByDesc(LogisticsOrder::getCreateTime).last("limit 1"));
    }

    private String answerTracking(String trackingNo, Long userId, List<Map<String, Object>> refs) {
        LogisticsOrder order = findOrder(trackingNo, userId);
        if (order == null) {
            return "没有查到对应的订单。请确认快递单号是否正确，或先在「智能选车 / 订单中心」创建订单。"
                    + "（系统只回答真实存在的订单，不会编造物流位置）";
        }
        LogisticsTracking last = trackingMapper.selectOne(Wrappers.<LogisticsTracking>lambdaQuery()
                .eq(LogisticsTracking::getOrderId, order.getId())
                .orderByDesc(LogisticsTracking::getSeq).last("limit 1"));
        Map<String, Object> ref = new LinkedHashMap<>();
        ref.put("orderId", order.getId());
        ref.put("trackingNo", order.getTrackingNo());
        ref.put("status", order.getStatus());
        refs.add(ref);

        if (last == null) {
            return "订单 " + order.getId() + "（单号 " + order.getTrackingNo() + "）当前状态为「"
                    + order.getStatus() + "」，暂无轨迹记录。";
        }
        return "订单 " + order.getId() + "（单号 " + order.getTrackingNo() + "）最近一条轨迹："
                + last.getNodeName() + " —— " + last.getDescription()
                + "，时间 " + (last.getOccurredAt() == null ? "-" : TIME.format(last.getOccurredAt()))
                + "。当前订单状态：" + order.getStatus() + "。轨迹为演示模拟数据。";
    }

    private String answerEta(String trackingNo, Long userId, List<Map<String, Object>> refs) {
        LogisticsOrder order = findOrder(trackingNo, userId);
        if (order == null) {
            return "没有查到对应订单，无法给出预计送达时间。请提供正确的快递单号。";
        }
        refs.add(Map.of("orderId", order.getId(), "trackingNo", order.getTrackingNo()));
        if ("已签收".equals(order.getStatus())) {
            return "订单 " + order.getId() + " 已于 "
                    + (order.getSignedAt() == null ? "-" : TIME.format(order.getSignedAt())) + " 签收完成。";
        }
        if (order.getEta() == null) {
            return "订单 " + order.getId() + " 目前状态为「" + order.getStatus()
                    + "」，尚未生成预计送达时间，请等待仓库排车后再查看。";
        }
        return "订单 " + order.getId() + " 预计送达时间：" + TIME.format(order.getEta())
                + "（当前状态：" + order.getStatus() + "，紧急程度：" + order.getUrgency() + "）。";
    }

    private String answerRecommendReason(List<Map<String, Object>> refs) {
        List<VehicleModel> models = vehicleModelMapper.selectList(Wrappers.<VehicleModel>lambdaQuery()
                .eq(VehicleModel::getEnabled, 1));
        StringBuilder sb = new StringBuilder("车辆推荐由后端规则引擎计算，权重为：安全适配 40%、时效 25%、成本 20%、可用性 15%。\n");
        sb.append("硬性约束会先过滤：载重、容积、冷链温控、极易碎货物防护要求。\n当前车型库：");
        for (VehicleModel m : models) {
            sb.append("\n· ").append(m.getName()).append("：载重 ").append(m.getLoadTon())
                    .append(" 吨 / 容积 ").append(m.getSpaceM3()).append(" m³ / 安全 ")
                    .append(m.getSafetyStars()).append(" 星 / 起步价 ¥").append(m.getPriceStart());
            refs.add(Map.of("vehicleKey", m.getVehicleKey(), "name", m.getName()));
        }
        return sb.toString();
    }

    private String answerRisk(List<Map<String, Object>> refs) {
        List<VehicleModel> highShock = vehicleModelMapper.selectList(Wrappers.<VehicleModel>lambdaQuery()
                .eq(VehicleModel::getEnabled, 1).eq(VehicleModel::getShockLevel, "high"));
        StringBuilder sb = new StringBuilder("降低破损风险的建议：\n");
        sb.append("1. 易碎/贵重货物优先选择「独立仓储运输车」，避免混装挤压；\n");
        sb.append("2. 使用防震泡沫、气柱袋固定，包裹间预留 5cm 以上间距；\n");
        sb.append("3. 生鲜货物必须选择冷链车，避免断链导致变质；\n");
        sb.append("4. 在智能选车页开启「安全模式」，系统会自动升级车型档位。\n");
        sb.append("当前具备高防震能力的车型：");
        for (VehicleModel m : highShock) {
            sb.append(m.getName()).append("（安全 ").append(m.getSafetyStars()).append(" 星） ");
            refs.add(Map.of("vehicleKey", m.getVehicleKey(), "name", m.getName()));
        }
        return sb.toString();
    }

    private String answerExceptions(List<Map<String, Object>> refs, List<String> suggestions) {
        List<LogisticsException> list = exceptionMapper.selectList(Wrappers.<LogisticsException>lambdaQuery()
                .ne(LogisticsException::getStatus, "已关闭")
                .orderByDesc(LogisticsException::getOccurTime).last("limit 5"));
        if (list.isEmpty()) {
            return "当前没有未关闭的物流异常。";
        }
        StringBuilder sb = new StringBuilder("当前未关闭异常 " + list.size() + " 条（按时间倒序）：\n");
        for (LogisticsException e : list) {
            sb.append("· [").append(levelText(e.getLevel())).append("] ").append(e.getType())
                    .append(" - ").append(e.getDescription())
                    .append("（状态：").append(e.getStatus()).append("，责任人：")
                    .append(e.getOwner() == null ? "未指派" : e.getOwner()).append("）\n");
            refs.add(Map.of("exceptionId", e.getId(), "type", e.getType(), "level", e.getLevel()));
        }
        suggestions.add("查看异常详情");
        suggestions.add("指派责任人");
        return sb.toString();
    }

    private String answerDelay(List<String> suggestions) {
        suggestions.add("查看运输异常");
        suggestions.add("联系快递员");
        return "配送延迟处理建议：\n"
                + "1. 在「异常事件中心 - 运输异常」查看延迟订单与责任人；\n"
                + "2. 检查运输线路状态（畅通/缓行/施工），必要时改走备用干线；\n"
                + "3. 若因车辆故障，调用备用车辆转运并更新客户预计送达时间；\n"
                + "4. 处理完成后在异常记录中填写结果并关闭，系统会同步驾驶舱指标。";
    }

    private String answerVehicles(List<Map<String, Object>> refs) {
        List<VehicleModel> models = vehicleModelMapper.selectList(Wrappers.<VehicleModel>lambdaQuery()
                .eq(VehicleModel::getEnabled, 1).orderByAsc(VehicleModel::getPriceStart));
        StringBuilder sb = new StringBuilder("车型区别：\n");
        for (VehicleModel m : models) {
            sb.append("· ").append(m.getName()).append("（").append(m.getVehicleKey()).append("）：")
                    .append(m.getSpecial()).append("；载重 ").append(m.getLoadTon())
                    .append(" 吨，容积 ").append(m.getSpaceM3()).append(" m³")
                    .append(m.getTempRange() == null ? "" : "，温区 " + m.getTempRange())
                    .append("\n");
            refs.add(Map.of("vehicleKey", m.getVehicleKey(), "name", m.getName()));
        }
        return sb.toString();
    }

    private String answerPlan(Long userId, List<Map<String, Object>> refs, List<String> suggestions) {
        suggestions.add("打开智能选车");
        List<TransportPlan> plans = userId == null ? List.of()
                : planMapper.selectList(Wrappers.<TransportPlan>lambdaQuery()
                .eq(TransportPlan::getUserId, userId)
                .orderByDesc(TransportPlan::getCreateTime).last("limit 3"));
        if (plans.isEmpty()) {
            return "选择运输方案的建议：\n1. 先填写货物类型、重量、体积与易碎程度；\n"
                    + "2. 查看系统推荐结果（含破损风险与运费），也可自主选择其他满足硬性条件的车型；\n"
                    + "3. 下单时勾选「保存为方案」，下次可直接复用。\n"
                    + "您目前还没有历史运输方案。";
        }
        StringBuilder sb = new StringBuilder("您最近的运输方案：\n");
        for (TransportPlan p : plans) {
            sb.append("· ").append(p.getName()).append("（").append(p.getVehicleKey())
                    .append("，").append(p.getWeightKg()).append("kg，已使用 ")
                    .append(p.getUseCount()).append(" 次）\n");
            refs.add(Map.of("planId", p.getId(), "name", p.getName()));
        }
        return sb.toString();
    }

    private String levelText(String level) {
        return switch (level == null ? "" : level) {
            case "high" -> "高风险";
            case "medium" -> "中风险";
            default -> "低风险";
        };
    }
}
