package com.logistics.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * logistics_exception
 */
@Data
@TableName("logistics_exception")
public class LogisticsException {

    @TableId(type = IdType.INPUT)
    /** 异常编号 EX-1001 */
    private String id;

    private String code;

    /** 配送延迟/温控超限/库存差异/车辆故障/月台等待超时/订单信息异常/仓储作业异常/能源消耗异常 */
    private String type;

    /** high/medium/low */
    private String level;

    /** 待处理/处理中/已关闭 */
    private String status;

    private String orderId;

    private String batchId;

    private String vehicleId;

    private String warehouseId;

    private String customer;

    private String courier;

    private String location;

    private LocalDateTime occurTime;

    private String description;

    private String suggestion;

    /** 责任人 */
    private String owner;

    private Integer progress;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

}
