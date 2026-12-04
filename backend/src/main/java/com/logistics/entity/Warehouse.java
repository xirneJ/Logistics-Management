package com.logistics.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * warehouse
 */
@Data
@TableName("warehouse")
public class Warehouse {

    @TableId(type = IdType.INPUT)
    /** 仓库编号 W-01 */
    private String id;

    private String name;

    private String city;

    private String address;

    /** 面积 */
    private BigDecimal areaM2;

    /** 库容(托) */
    private Integer capacity;

    /** 已用(托) */
    private Integer used;

    /** 温区，逗号分隔 */
    private String tempZones;

    private String manager;

    private String phone;

    private String status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

}
