package com.logistics.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * work_order
 */
@Data
@TableName("work_order")
public class WorkOrder {

    @TableId(type = IdType.INPUT)
    /** CK2610-01 */
    private String id;

    /** inbound/outbound */
    private String type;

    private String orderId;

    private String warehouseId;

    private String goodsName;

    private Integer quantity;

    /** 待到货/到货登记/入库确认/上架完成 或 待拣货/拣货中/复核完成/装车完成 */
    private String status;

    private String operator;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

}
