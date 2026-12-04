package com.logistics.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;


/**
 * customer
 */
@Data
@TableName("customer")
public class Customer {

    @TableId(type = IdType.INPUT)
    /** 客户编号 CU-01 */
    private String id;

    private String name;

    private String contact;

    private String phone;

    private String address;

    private String city;

    /** A/B/C */
    private String level;

    /** 合作中/暂停/洽谈中 */
    private String cooperation;

    /** 信用分 */
    private Integer credit;

    private LocalDateTime createdAt;

}
