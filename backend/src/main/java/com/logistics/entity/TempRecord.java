package com.logistics.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

import java.math.BigDecimal;

/**
 * temp_record
 */
@Data
@TableName("temp_record")
public class TempRecord {

    @TableId(type = IdType.INPUT)
    /** TM-01 */
    private String id;

    /** order/batch/vehicle */
    private String targetType;

    private String targetId;

    private String tempZone;

    private BigDecimal minTemp;

    private BigDecimal maxTemp;

    /** JSON: [{time,temp,abnormal}] */
    private String points;

    private Integer abnormalCount;

    private LocalDateTime createdAt;

}
