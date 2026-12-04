package com.logistics.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;


/**
 * energy_tip
 */
@Data
@TableName("energy_tip")
public class EnergyTip {

    @TableId(type = IdType.INPUT)
    private String id;

    private String title;

    private String description;

    private BigDecimal savingKwh;

    private String level;

    /** 待处理/已处理 */
    private String status;

    private LocalDateTime createdAt;

}
