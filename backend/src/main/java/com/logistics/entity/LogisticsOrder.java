package com.logistics.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * logistics_order
 */
@Data
@TableName("logistics_order")
public class LogisticsOrder {

    @TableId(type = IdType.INPUT)
    /** 订单编号 CO2610-001 */
    private String id;

    /** 业务订单号 */
    private String orderNo;

    /** 快递单号 */
    private String trackingNo;

    /** 下单用户 */
    private Long userId;

    /** 客户 */
    private String customerId;

    private String customerName;

    private String goodsId;

    private String goodsName;

    private String category;

    private BigDecimal weightKg;

    private BigDecimal volumeM3;

    private Integer quantity;

    private String unit;

    /** 货物价值 */
    private BigDecimal goodsValue;

    /** normal/low/mid/high/extreme */
    private String fragility;

    private String tempZone;

    private Integer needCold;

    private Integer needShock;

    private Integer needAlone;

    private String senderName;

    private String senderPhone;

    private String fromAddress;

    private String receiverName;

    private String receiverPhone;

    private String toAddress;

    private String fromCity;

    private String toCity;

    private String warehouseId;

    /** 承运车辆 */
    private String vehicleId;

    /** 车型 key */
    private String vehicleKey;

    private String courierId;

    /** 待审核/已审核/拣货中/待出库/运输中/已签收/已取消/异常 */
    private String status;

    /** 未分配/已排车/配送中/已送达 */
    private String deliveryStatus;

    private BigDecimal amount;

    /** 普件/加急/当日达 */
    private String urgency;

    private LocalDateTime appointTime;

    /** 预计送达 */
    private LocalDateTime eta;

    private LocalDateTime signedAt;

    private String remark;

    /** 逗号分隔批次 */
    private String batchIds;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

}
