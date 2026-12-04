package com.logistics.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * courier_task
 */
@Data
@TableName("courier_task")
public class CourierTask {

    @TableId(type = IdType.INPUT)
    /** 任务编号 TK2610-01 */
    private String id;

    private String taskNo;

    private String orderId;

    private String courierId;

    private String vehicleId;

    private String routeId;

    /** 待分配/待执行/配送中/已签收/已取消 */
    private String status;

    private String fromAddress;

    private String toAddress;

    private LocalDateTime appointTime;

    private LocalDateTime startedAt;

    private LocalDateTime signedAt;

    private String remark;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

}
