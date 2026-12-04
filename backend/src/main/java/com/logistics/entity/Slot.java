package com.logistics.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;


/**
 * slot
 */
@Data
@TableName("slot")
public class Slot {

    @TableId(type = IdType.INPUT)
    /** 库位编码 A-01-01 */
    private String code;

    private String zone;

    private String warehouseId;

    /** empty/occupied/near-expiry/abnormal */
    private String status;

    private String goodsName;

    private String batchId;

    private Integer quantity;

    private String tempZone;

}
