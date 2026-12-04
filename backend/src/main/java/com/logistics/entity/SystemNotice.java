package com.logistics.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;


/**
 * system_notice
 */
@Data
@TableName("system_notice")
public class SystemNotice {

    @TableId(type = IdType.INPUT)
    private String id;

    private String title;

    private String content;

    /** info/warn/error/success */
    private String type;

    private Integer isRead;

    /** 为空表示全局 */
    private Long userId;

    private LocalDateTime createdAt;

}
