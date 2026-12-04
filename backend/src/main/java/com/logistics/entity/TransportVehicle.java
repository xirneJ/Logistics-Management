package com.logistics.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * transport_vehicle
 */
@Data
@TableName("transport_vehicle")
public class TransportVehicle {

    @TableId(type = IdType.INPUT)
    /** 车辆编号 V-01 */
    private String id;

    /** 车牌 */
    private String plate;

    /** 车辆型号 */
    private String model;

    /** 关联车型 */
    private String vehicleKey;

    private BigDecimal loadTon;

    private BigDecimal volumeM3;

    private String tempRange;

    /** 柴油/新能源 */
    private String energy;

    /** idle/delivering/maintenance/abnormal */
    private String status;

    private String warehouseId;

    private String currentTask;

    private Integer mileageKm;

    private String driverId;

    /** 当前任务数 */
    private Integer taskCount;

    private String maintenanceNote;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

}
