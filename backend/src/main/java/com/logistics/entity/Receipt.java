package com.logistics.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * receipt
 */
@Data
@TableName("receipt")
public class Receipt {

    @TableId(type = IdType.INPUT)
    /** RC-01 */
    private String id;

    private String orderId;

    private String trackingNo;

    private String customer;

    private String goodsName;

    private Integer quantity;

    private LocalDateTime signedAt;

    private String signer;

    /** 已签收/待签收/异常签收 */
    private String status;

    private LocalDateTime createdAt;

}
