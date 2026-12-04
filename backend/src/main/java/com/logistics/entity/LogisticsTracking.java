package com.logistics.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * logistics_tracking
 */
@Data
@TableName("logistics_tracking")
public class LogisticsTracking {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String orderId;

    private String trackingNo;

    /** 节点名称 */
    private String nodeName;

    private String address;

    private BigDecimal lng;

    private BigDecimal lat;

    /** 状态文案 */
    private String status;

    /** pending/shipping/delivered/exception */
    private String statusKey;

    private String description;

    /** scan/truck/station/deliver/sign */
    private String icon;

    /** 顺序号，越大越新 */
    private Integer seq;

    private LocalDateTime occurredAt;

    /** manual/simulate/real */
    private String sourceType;

    private LocalDateTime createdAt;

}
