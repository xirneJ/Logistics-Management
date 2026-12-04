package com.logistics.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * logistics_node
 */
@Data
@TableName("logistics_node")
public class LogisticsNode {

    @TableId(type = IdType.INPUT)
    /** 节点编号 N-01 */
    private String id;

    private String code;

    private String name;

    /** center/hub/station */
    private String type;

    /** normal/busy/warn */
    private String status;

    private BigDecimal lng;

    private BigDecimal lat;

    /** 所在城市 */
    private String area;

    private String address;

    private String manager;

    private String phone;

    private Integer vehicles;

    private Integer orders;

    /** 负载率 0-100 */
    private Integer loadRate;

    /** 最大处理能力 */
    private Integer capacity;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

}
