package com.logistics.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * batch
 */
@Data
@TableName("batch")
public class Batch {

    @TableId(type = IdType.INPUT)
    /** 批次号 B2610-01 */
    private String id;

    private String goodsId;

    private String goodsName;

    private String warehouseId;

    private Integer quantity;

    private LocalDate produceDate;

    private LocalDate expireDate;

    private String tempZone;

    /** 在库/部分出库/已出库 */
    private String status;

    private LocalDateTime createdAt;

}
