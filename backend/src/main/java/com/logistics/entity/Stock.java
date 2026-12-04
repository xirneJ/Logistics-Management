package com.logistics.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * stock
 */
@Data
@TableName("stock")
public class Stock {

    @TableId(type = IdType.INPUT)
    /** 库存编号 ST-01 */
    private String id;

    private String warehouseId;

    private String goodsId;

    private String goodsName;

    private String batchId;

    private Integer quantity;

    private String unit;

    private String tempZone;

    private LocalDate expireDate;

    /** normal/low/near-expiry/abnormal */
    private String status;

    private LocalDateTime updatedAt;

}
