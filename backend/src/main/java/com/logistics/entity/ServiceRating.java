package com.logistics.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;


/**
 * service_rating
 */
@Data
@TableName("service_rating")
public class ServiceRating {

    @TableId(type = IdType.INPUT)
    /** SR-01 */
    private String id;

    private String orderId;

    private String customerId;

    private String customerName;

    private Integer score;

    private String tags;

    private String content;

    private LocalDateTime createdAt;

}
