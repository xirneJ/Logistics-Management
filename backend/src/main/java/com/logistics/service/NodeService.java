package com.logistics.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.logistics.common.BizException;
import com.logistics.entity.CourierInfo;
import com.logistics.entity.LogisticsNode;
import com.logistics.entity.TransportRoute;
import com.logistics.mapper.CourierInfoMapper;
import com.logistics.mapper.LogisticsNodeMapper;
import com.logistics.mapper.TransportRouteMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.*;

/**
 * 物流节点与线路（模拟坐标，可替换为高德/百度地图数据源）
 */
@Service
@RequiredArgsConstructor
public class NodeService {

    private final LogisticsNodeMapper nodeMapper;
    private final TransportRouteMapper routeMapper;
    private final CourierInfoMapper courierMapper;

    public List<LogisticsNode> list(String type, String status, String city) {
        return nodeMapper.selectList(Wrappers.<LogisticsNode>lambdaQuery()
                .eq(StringUtils.hasText(type), LogisticsNode::getType, type)
                .eq(StringUtils.hasText(status), LogisticsNode::getStatus, status)
                .like(StringUtils.hasText(city), LogisticsNode::getArea, city)
                .orderByAsc(LogisticsNode::getType)
                .orderByDesc(LogisticsNode::getLoadRate));
    }

    public LogisticsNode detail(String id) {
        LogisticsNode node = nodeMapper.selectById(id);
        if (node == null) {
            throw BizException.notFound("物流节点不存在: " + id);
        }
        return node;
    }

    public List<TransportRoute> routes(String fromCity, String toCity) {
        return routeMapper.selectList(Wrappers.<TransportRoute>lambdaQuery()
                .like(StringUtils.hasText(fromCity), TransportRoute::getFromCity, fromCity)
                .like(StringUtils.hasText(toCity), TransportRoute::getToCity, toCity)
                .orderByAsc(TransportRoute::getCode));
    }

    /** 车辆/快递员位置（演示坐标） */
    public List<Map<String, Object>> vehiclePositions() {
        List<CourierInfo> couriers = courierMapper.selectList(Wrappers.<CourierInfo>lambdaQuery()
                .isNotNull(CourierInfo::getLng));
        List<Map<String, Object>> list = new ArrayList<>();
        for (CourierInfo c : couriers) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", c.getId());
            m.put("name", c.getName());
            m.put("status", c.getStatus());
            m.put("lng", c.getLng());
            m.put("lat", c.getLat());
            m.put("vehicleId", c.getVehicleId());
            m.put("area", c.getArea());
            m.put("dataSource", "simulate");
            list.add(m);
        }
        return list;
    }

    /** 节点负载统计 */
    public Map<String, Object> loadStats() {
        List<LogisticsNode> nodes = nodeMapper.selectList(null);
        double avg = nodes.stream().mapToInt(n -> n.getLoadRate() == null ? 0 : n.getLoadRate()).average().orElse(0);
        long warn = nodes.stream().filter(n -> "warn".equals(n.getStatus())).count();
        long busy = nodes.stream().filter(n -> "busy".equals(n.getStatus())).count();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("total", nodes.size());
        data.put("avgLoad", Math.round(avg * 10) / 10.0);
        data.put("warnCount", warn);
        data.put("busyCount", busy);
        data.put("nodes", nodes);
        return data;
    }

    @Transactional
    public LogisticsNode create(Map<String, Object> body) {
        Long count = nodeMapper.selectCount(null);
        LogisticsNode n = new LogisticsNode();
        n.setId(String.valueOf(body.getOrDefault("code", "N" + ((count == null ? 0 : count) + 1))));
        n.setCode(String.valueOf(body.getOrDefault("code", n.getId())));
        n.setName(String.valueOf(body.getOrDefault("name", "新增节点")));
        n.setType(String.valueOf(body.getOrDefault("type", "station")));
        n.setStatus(String.valueOf(body.getOrDefault("status", "normal")));
        n.setLng(new BigDecimal(String.valueOf(body.getOrDefault("lng", "0"))));
        n.setLat(new BigDecimal(String.valueOf(body.getOrDefault("lat", "0"))));
        n.setArea(str(body.get("area")));
        n.setAddress(str(body.get("address")));
        n.setManager(str(body.get("manager")));
        n.setPhone(str(body.get("phone")));
        n.setVehicles(num(body.get("vehicles")));
        n.setOrders(num(body.get("orders")));
        n.setLoadRate(num(body.get("load")));
        n.setCapacity(num(body.get("capacity")));
        nodeMapper.insert(n);
        return n;
    }

    @Transactional
    public LogisticsNode update(String id, Map<String, Object> body) {
        LogisticsNode n = detail(id);
        if (body.get("name") != null) n.setName(str(body.get("name")));
        if (body.get("type") != null) n.setType(str(body.get("type")));
        if (body.get("status") != null) n.setStatus(str(body.get("status")));
        if (body.get("manager") != null) n.setManager(str(body.get("manager")));
        if (body.get("phone") != null) n.setPhone(str(body.get("phone")));
        if (body.get("capacity") != null) n.setCapacity(num(body.get("capacity")));
        if (body.get("load") != null) n.setLoadRate(num(body.get("load")));
        nodeMapper.updateById(n);
        return n;
    }

    @Transactional
    public void delete(String id) {
        detail(id);
        nodeMapper.deleteById(id);
    }

    private String str(Object o) {
        return o == null ? null : String.valueOf(o);
    }

    private int num(Object o) {
        if (o == null) {
            return 0;
        }
        try {
            return Integer.parseInt(String.valueOf(o));
        } catch (Exception e) {
            return 0;
        }
    }
}
