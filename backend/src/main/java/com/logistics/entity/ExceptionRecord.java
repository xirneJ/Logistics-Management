package com.logistics.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;


/**
 * exception_record
 */
@Data
@TableName("exception_record")
public class ExceptionRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String exceptionId;

    /** 发现异常/风险评估/生成建议/人工确认/执行处理/记录结果/完成关闭 */
    private String step;

    private String operator;

    private String note;

    private LocalDateTime createdAt;

}
