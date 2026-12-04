package com.logistics.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;


/**
 * transport_route
 */
@Data
@TableName("transport_route")
public class TransportRoute {

    @TableId(type = IdType.INPUT)
    /** 线路编号 RT-01 */
    private String id;

    private String code;

    private String name;

    private String fromNode;

    private String toNode;

    private String fromCity;

    private String toCity;

    private Integer distanceKm;

    private BigDecimal durationH;

    /** 畅通/缓行/施工 */
    private String status;

    private Integer vehicles;

    private Integer loadRate;

}
