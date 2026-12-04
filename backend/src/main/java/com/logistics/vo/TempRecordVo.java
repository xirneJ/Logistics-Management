package com.logistics.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 温控记录返回结构。
 * 数据库 temp_record.points 为 JSON 文本（[{time,temp,abnormal}]），此处解析为结构化数组，
 * 并标注 dataSource=history（历史记录，非实时传感器数据）。
 */
@Data
public class TempRecordVo {

    private String id;

    /** order / batch / vehicle */
    private String targetType;

    private String targetId;

    /** cold / frozen / deep / constant / normal */
    private String tempZone;

    /** 温区下限（映射 temp_record.min_temp） */
    private BigDecimal min;

    /** 温区上限（映射 temp_record.max_temp） */
    private BigDecimal max;

    private List<TempPointVo> points;

    private Integer abnormalCount;

    /** 是否存在超限点位，便于前端筛选 */
    private Boolean abnormal;

    /** 记录生成时间（temp_record.created_at） */
    private String createdAt;

    /** 数据来源：history=数据库历史记录，非实时传感器 */
    private String dataSource = "history";

    @Data
    public static class TempPointVo {
        private String time;
        private BigDecimal temp;
        private Boolean abnormal;
    }
}
