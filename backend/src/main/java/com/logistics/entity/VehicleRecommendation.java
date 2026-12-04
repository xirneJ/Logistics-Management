package com.logistics.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

import java.math.BigDecimal;

/**
 * vehicle_recommendation
 */
@Data
@TableName("vehicle_recommendation")
public class VehicleRecommendation {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String orderId;

    private String cargoType;

    private BigDecimal weightKg;

    private BigDecimal volumeM3;

    private String fragility;

    private BigDecimal goodsValue;

    private Integer needCold;

    private String recommendKey;

    /** 破损风险分 2-99 */
    private Integer score;

    private String riskLevel;

    /** JSON 数组 */
    private String reasons;

    private String advice;

    private LocalDateTime createdAt;

}
