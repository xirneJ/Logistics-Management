package com.logistics.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

/**
 * vehicle_model
 */
@Data
@TableName("vehicle_model")
public class VehicleModel {

    @TableId(type = IdType.INPUT)
    /** small/medium/independent/cold/oversized */
    private String vehicleKey;

    private String name;

    private String emoji;

    /** 最大载重吨 */
    private BigDecimal loadTon;

    /** 最大容积 */
    private BigDecimal spaceM3;

    private Integer safetyStars;

    private BigDecimal priceStart;

    /** mid/high */
    private String shockLevel;

    private Integer independentCabin;

    private Integer refrigerated;

    private String tempRange;

    /** 逗号分隔货物类型 key */
    private String suitFor;

    private String special;

    private String description;

    private String badge;

    private Integer enabled;

}
