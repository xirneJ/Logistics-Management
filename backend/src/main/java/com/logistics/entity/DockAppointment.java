package com.logistics.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;


/**
 * dock_appointment
 */
@Data
@TableName("dock_appointment")
public class DockAppointment {

    @TableId(type = IdType.INPUT)
    /** DP-01 */
    private String id;

    private String dockNo;

    private String plate;

    /** HH:mm */
    private String startTime;

    private BigDecimal durationH;

    /** 卸货入库/装车出库 */
    private String workType;

    private String customer;

    /** 待到达/装卸中/已完成 */
    private String status;

    private LocalDateTime createdAt;

}
