package com.logistics.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;


/**
 * goods
 */
@Data
@TableName("goods")
public class Goods {

    @TableId(type = IdType.INPUT)
    /** 货物编号 G-01 */
    private String id;

    private String name;

    /** 品类 */
    private String category;

    private String unit;

    /** cold/frozen/deep/constant/normal */
    private String tempZone;

    /** 保质期(天) */
    private Integer shelfLife;

    /** 参考单价 */
    private BigDecimal price;

}
