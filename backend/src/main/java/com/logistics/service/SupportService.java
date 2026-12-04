package com.logistics.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.logistics.common.BizException;
import com.logistics.entity.*;
import com.logistics.mapper.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 仓储、库存、月台、能耗、客户服务等支撑域
 */
@Service
@RequiredArgsConstructor
public class SupportService {

    private final WarehouseMapper warehouseMapper;
    private final CustomerMapper customerMapper;
    private final GoodsMapper goodsMapper;
    private final BatchMapper batchMapper;
    private final StockMapper stockMapper;
    private final SlotMapper slotMapper;
    private final WorkOrderMapper workOrderMapper;
    private final DockAppointmentMapper dockMapper;
    private final EnergyDeviceMapper deviceMapper;
    private final EnergyTipMapper tipMapper;
    private final PickupAppointmentMapper pickupMapper;
    private final ReceiptMapper receiptMapper;
    private final ServiceRatingMapper ratingMapper;
    private final SystemNoticeMapper noticeMapper;

    // ---------- 只读 ----------

    public List<Warehouse> warehouses() {
        return warehouseMapper.selectList(Wrappers.<Warehouse>lambdaQuery().orderByAsc(Warehouse::getId));
    }

    public List<Customer> customers(String keyword) {
        return customerMapper.selectList(Wrappers.<Customer>lambdaQuery()
                .like(StringUtils.hasText(keyword), Customer::getName, keyword)
                .orderByAsc(Customer::getId));
    }

    public List<Goods> goods() {
        return goodsMapper.selectList(Wrappers.<Goods>lambdaQuery().orderByAsc(Goods::getId));
    }

    public List<Batch> batches(String warehouseId) {
        return batchMapper.selectList(Wrappers.<Batch>lambdaQuery()
                .eq(StringUtils.hasText(warehouseId), Batch::getWarehouseId, warehouseId)
                .orderByAsc(Batch::getId));
    }

    public List<Stock> stocks(String warehouseId, String status) {
        return stockMapper.selectList(Wrappers.<Stock>lambdaQuery()
                .eq(StringUtils.hasText(warehouseId), Stock::getWarehouseId, warehouseId)
                .eq(StringUtils.hasText(status), Stock::getStatus, status)
                .orderByAsc(Stock::getId));
    }

    public List<Slot> slots(String warehouseId) {
        return slotMapper.selectList(Wrappers.<Slot>lambdaQuery()
                .eq(StringUtils.hasText(warehouseId), Slot::getWarehouseId, warehouseId)
                .orderByAsc(Slot::getCode));
    }

    public List<WorkOrder> workOrders(String type, String status) {
        return workOrderMapper.selectList(Wrappers.<WorkOrder>lambdaQuery()
                .eq(StringUtils.hasText(type), WorkOrder::getType, type)
                .eq(StringUtils.hasText(status), WorkOrder::getStatus, status)
                .orderByAsc(WorkOrder::getId));
    }

    public List<DockAppointment> docks() {
        return dockMapper.selectList(Wrappers.<DockAppointment>lambdaQuery().orderByAsc(DockAppointment::getId));
    }

    public List<EnergyDevice> devices() {
        return deviceMapper.selectList(Wrappers.<EnergyDevice>lambdaQuery().orderByAsc(EnergyDevice::getId));
    }

    public List<EnergyTip> tips() {
        return tipMapper.selectList(Wrappers.<EnergyTip>lambdaQuery().orderByAsc(EnergyTip::getId));
    }

    public List<PickupAppointment> pickups() {
        return pickupMapper.selectList(Wrappers.<PickupAppointment>lambdaQuery()
                .orderByDesc(PickupAppointment::getCreatedAt));
    }

    public List<Receipt> receipts() {
        return receiptMapper.selectList(Wrappers.<Receipt>lambdaQuery().orderByDesc(Receipt::getCreatedAt));
    }

    public List<ServiceRating> ratings() {
        return ratingMapper.selectList(Wrappers.<ServiceRating>lambdaQuery().orderByDesc(ServiceRating::getCreatedAt));
    }

    public List<SystemNotice> notices() {
        return noticeMapper.selectList(Wrappers.<SystemNotice>lambdaQuery().orderByDesc(SystemNotice::getCreatedAt));
    }

    // ---------- 写操作 ----------

    @Transactional
    public Stock adjustStock(String stockId, int delta, String reason) {
        Stock s = stockMapper.selectById(stockId);
        if (s == null) {
            throw BizException.notFound("库存记录不存在");
        }
        int next = (s.getQuantity() == null ? 0 : s.getQuantity()) + delta;
        if (next < 0) {
            throw new BizException("库存不足，当前仅 " + s.getQuantity());
        }
        s.setQuantity(next);
        s.setStatus(next == 0 ? "low" : s.getStatus());
        stockMapper.updateById(s);
        return s;
    }

    @Transactional
    public WorkOrder advanceWork(String id) {
        WorkOrder w = workOrderMapper.selectById(id);
        if (w == null) {
            throw BizException.notFound("作业单不存在");
        }
        List<String> inbound = List.of("待到货", "到货登记", "入库确认", "上架完成");
        List<String> outbound = List.of("待拣货", "拣货中", "复核完成", "装车完成");
        List<String> flow = "inbound".equals(w.getType()) ? inbound : outbound;
        int idx = flow.indexOf(w.getStatus());
        if (idx < 0 || idx >= flow.size() - 1) {
            throw new BizException("作业单已处于最终状态: " + w.getStatus());
        }
        w.setStatus(flow.get(idx + 1));
        w.setUpdatedAt(LocalDateTime.now());
        workOrderMapper.updateById(w);
        return w;
    }

    @Transactional
    public DockAppointment dockAction(String id, String action) {
        DockAppointment d = dockMapper.selectById(id);
        if (d == null) {
            throw BizException.notFound("月台预约不存在");
        }
        switch (action) {
            case "arrive" -> d.setStatus("装卸中");
            case "finish" -> d.setStatus("已完成");
            default -> throw new BizException("不支持的动作: " + action);
        }
        dockMapper.updateById(d);
        return d;
    }

    @Transactional
    public EnergyTip markTipDone(String id) {
        EnergyTip t = tipMapper.selectById(id);
        if (t == null) {
            throw BizException.notFound("节能建议不存在");
        }
        t.setStatus("已处理");
        tipMapper.updateById(t);
        return t;
    }

    @Transactional
    public EnergyDevice toggleDevice(String id) {
        EnergyDevice d = deviceMapper.selectById(id);
        if (d == null) {
            throw BizException.notFound("设备不存在");
        }
        d.setStatus("运行中".equals(d.getStatus()) ? "待机" : "运行中");
        deviceMapper.updateById(d);
        return d;
    }

    @Transactional
    public PickupAppointment createPickup(Map<String, Object> body) {
        Long count = pickupMapper.selectCount(null);
        PickupAppointment p = new PickupAppointment();
        p.setId("PA-" + String.format("%02d", (count == null ? 0 : count) + 1));
        p.setCustomerId(String.valueOf(body.getOrDefault("customerId", "CU-01")));
        p.setCustomerName(body.get("customerName") == null ? null : String.valueOf(body.get("customerName")));
        p.setWarehouseId(body.get("warehouseId") == null ? null : String.valueOf(body.get("warehouseId")));
        p.setAppointTime(LocalDateTime.now().plusHours(4));
        p.setGoods(body.get("goods") == null ? null : String.valueOf(body.get("goods")));
        p.setQuantity(body.get("quantity") == null ? 0 : Integer.parseInt(String.valueOf(body.get("quantity"))));
        p.setMethod(String.valueOf(body.getOrDefault("method", "自提")));
        p.setStatus("待确认");
        p.setCreatedAt(LocalDateTime.now());
        pickupMapper.insert(p);
        return p;
    }

    @Transactional
    public PickupAppointment pickupStatus(String id, String status) {
        PickupAppointment p = pickupMapper.selectById(id);
        if (p == null) {
            throw BizException.notFound("预约记录不存在");
        }
        List<String> allowed = List.of("待确认", "已确认", "已完成", "已取消");
        if (!allowed.contains(status)) {
            throw new BizException("非法的预约状态: " + status);
        }
        if ("已完成".equals(p.getStatus())) {
            throw new BizException("已完成预约不能修改");
        }
        p.setStatus(status);
        pickupMapper.updateById(p);
        return p;
    }

    @Transactional
    public ServiceRating createRating(Map<String, Object> body) {
        Long count = ratingMapper.selectCount(null);
        ServiceRating r = new ServiceRating();
        r.setId("SR-" + String.format("%02d", (count == null ? 0 : count) + 1));
        r.setOrderId(body.get("orderId") == null ? null : String.valueOf(body.get("orderId")));
        r.setCustomerId(body.get("customerId") == null ? null : String.valueOf(body.get("customerId")));
        r.setCustomerName(body.get("customerName") == null ? null : String.valueOf(body.get("customerName")));
        r.setScore(body.get("score") == null ? 5 : Integer.parseInt(String.valueOf(body.get("score"))));
        r.setTags(body.get("tags") == null ? null : String.valueOf(body.get("tags")));
        r.setContent(body.get("content") == null ? null : String.valueOf(body.get("content")));
        r.setCreatedAt(LocalDateTime.now());
        ratingMapper.insert(r);
        return r;
    }

    @Transactional
    public Map<String, Object> readNotice(String id) {
        SystemNotice n = noticeMapper.selectById(id);
        if (n == null) {
            throw BizException.notFound("通知不存在");
        }
        n.setIsRead(1);
        noticeMapper.updateById(n);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", n.getId());
        m.put("read", true);
        return m;
    }
}
