package com.logistics.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * courier_info
 */
@Data
@TableName("courier_info")
public class CourierInfo {

    @TableId(type = IdType.INPUT)
    /** 快递员编号 C-01 */
    private String id;

    /** 工号 */
    private String workNo;

    private String name;

    /** 虚拟演示号码 */
    private String phone;

    /** 配送区域 */
    private String area;

    private String vehicleId;

    /** 绑定登录账号 */
    private Long userId;

    /** 配送中/待命/休息/离线 */
    private String status;

    private Integer todayCount;

    private Integer finished;

    private BigDecimal rating;

    private BigDecimal lng;

    private BigDecimal lat;

    private String routeFrom;

    private String routeTo;

    private String note;

    private LocalDate joinedAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

}
