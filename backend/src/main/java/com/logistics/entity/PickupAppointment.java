package com.logistics.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * pickup_appointment
 */
@Data
@TableName("pickup_appointment")
public class PickupAppointment {

    @TableId(type = IdType.INPUT)
    /** PA-01 */
    private String id;

    private String customerId;

    private String customerName;

    private String warehouseId;

    private LocalDateTime appointTime;

    private String goods;

    private Integer quantity;

    /** 自提/送货 */
    private String method;

    /** 待确认/已确认/已完成/已取消 */
    private String status;

    private LocalDateTime createdAt;

}
