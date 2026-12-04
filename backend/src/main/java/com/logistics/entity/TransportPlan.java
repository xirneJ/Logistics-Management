package com.logistics.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * transport_plan
 */
@Data
@TableName("transport_plan")
public class TransportPlan {

    @TableId(type = IdType.INPUT)
    /** 方案编号 PL-01 */
    private String id;

    private Long userId;

    private String name;

    private String vehicleKey;

    private String cargoType;

    private String fragility;

    private BigDecimal weightKg;

    private String fromCity;

    private String toCity;

    private BigDecimal price;

    private Integer estimatedHours;

    private Integer useCount;

    private String note;

    /** 关联订单 */
    private String orderId;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

}
