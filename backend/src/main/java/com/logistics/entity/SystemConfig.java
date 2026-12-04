package com.logistics.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;


/**
 * system_config
 */
@Data
@TableName("system_config")
public class SystemConfig {

    @TableId(type = IdType.INPUT)
    private String configKey;

    private String configValue;

    private String remark;

    private LocalDateTime updatedAt;

}
