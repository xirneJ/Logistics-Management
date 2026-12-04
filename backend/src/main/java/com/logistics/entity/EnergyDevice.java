package com.logistics.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

import java.math.BigDecimal;

/**
 * energy_device
 */
@Data
@TableName("energy_device")
public class EnergyDevice {

    @TableId(type = IdType.INPUT)
    /** ED-01 */
    private String id;

    private String name;

    /** 制冷机组/冷凝机组/冷风机/储能机组 */
    private String type;

    private String warehouseId;

    private String zone;

    /** 运行中/待机/异常 */
    private String status;

    private BigDecimal powerKw;

    private BigDecimal todayKwh;

    private BigDecimal runHours;

    private LocalDateTime updatedAt;

}
