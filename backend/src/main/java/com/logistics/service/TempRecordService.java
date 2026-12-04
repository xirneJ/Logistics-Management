package com.logistics.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.logistics.common.BizException;
import com.logistics.common.PageResult;
import com.logistics.entity.TempRecord;
import com.logistics.mapper.TempRecordMapper;
import com.logistics.vo.TempRecordVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 温控记录查询：
 * 数据全部来自 temp_record 表，points 字段为 JSON 文本，读取时解析为结构化点位。
 * 不生成任何模拟点位，缺失即返回空列表。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TempRecordService {

    private static final Set<String> TARGET_TYPES = Set.of("order", "batch", "vehicle");
    private static final Set<String> TEMP_ZONES = Set.of("cold", "frozen", "deep", "constant", "normal");
    private static final int MAX_PAGE_SIZE = 100;

    private final TempRecordMapper tempRecordMapper;
    private final ObjectMapper objectMapper;

    /**
     * 分页查询温控记录。
     *
     * @param targetType   监控对象类型 order/batch/vehicle
     * @param targetId     监控对象编号（模糊匹配）
     * @param tempZone     温区
     * @param minTemp      温度下限：返回温区与 [minTemp,maxTemp] 有交集的记录
     * @param maxTemp      温度上限
     * @param abnormalOnly true 仅返回存在超限点位的记录
     * @param startDate    起始日期 yyyy-MM-dd（按 created_at）
     * @param endDate      结束日期 yyyy-MM-dd（含当天）
     */
    public PageResult<TempRecordVo> page(int page, int size,
                                         String targetType, String targetId, String tempZone,
                                         String minTemp, String maxTemp, Boolean abnormalOnly,
                                         String startDate, String endDate) {
        if (page < 1) {
            throw new BizException("页码必须大于等于 1");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new BizException("每页条数必须在 1~" + MAX_PAGE_SIZE + " 之间");
        }
        if (StringUtils.hasText(targetType) && !TARGET_TYPES.contains(targetType)) {
            throw new BizException("监控对象类型只能是 order / batch / vehicle");
        }
        if (StringUtils.hasText(tempZone) && !TEMP_ZONES.contains(tempZone)) {
            throw new BizException("温区只能是 cold / frozen / deep / constant / normal");
        }

        BigDecimal low = parseTemp(minTemp, "温度下限");
        BigDecimal high = parseTemp(maxTemp, "温度上限");
        if (low != null && high != null && low.compareTo(high) > 0) {
            throw new BizException("温度下限不能大于温度上限");
        }
        LocalDate start = parseDate(startDate, "起始日期");
        LocalDate end = parseDate(endDate, "结束日期");
        if (start != null && end != null && start.isAfter(end)) {
            throw new BizException("起始日期不能晚于结束日期");
        }

        LambdaQueryWrapper<TempRecord> query = Wrappers.<TempRecord>lambdaQuery();
        if (StringUtils.hasText(targetType)) {
            query.eq(TempRecord::getTargetType, targetType);
        }
        if (StringUtils.hasText(targetId)) {
            query.like(TempRecord::getTargetId, targetId.trim());
        }
        if (StringUtils.hasText(tempZone)) {
            query.eq(TempRecord::getTempZone, tempZone);
        }
        // 温区区间与查询区间求交集：记录上限 >= 查询下限 且 记录下限 <= 查询上限
        if (low != null) {
            query.ge(TempRecord::getMaxTemp, low);
        }
        if (high != null) {
            query.le(TempRecord::getMinTemp, high);
        }
        if (Boolean.TRUE.equals(abnormalOnly)) {
            query.gt(TempRecord::getAbnormalCount, 0);
        }
        if (start != null) {
            query.ge(TempRecord::getCreatedAt, start.atStartOfDay());
        }
        if (end != null) {
            query.lt(TempRecord::getCreatedAt, end.plusDays(1).atStartOfDay());
        }
        query.orderByDesc(TempRecord::getCreatedAt).orderByAsc(TempRecord::getId);

        IPage<TempRecord> result = tempRecordMapper.selectPage(new Page<>(page, size), query);
        List<TempRecordVo> records = result.getRecords().stream().map(this::toVo).collect(Collectors.toList());
        return PageResult.of(records, result.getTotal(), page, size);
    }

    /** 温控记录详情（含完整点位序列，供趋势图使用） */
    public TempRecordVo detail(String id) {
        TempRecord record = tempRecordMapper.selectById(id);
        if (record == null) {
            throw BizException.notFound("温控记录不存在: " + id);
        }
        return toVo(record);
    }

    private TempRecordVo toVo(TempRecord record) {
        TempRecordVo vo = new TempRecordVo();
        vo.setId(record.getId());
        vo.setTargetType(record.getTargetType());
        vo.setTargetId(record.getTargetId());
        vo.setTempZone(record.getTempZone());
        vo.setMin(record.getMinTemp());
        vo.setMax(record.getMaxTemp());
        vo.setAbnormalCount(record.getAbnormalCount() == null ? 0 : record.getAbnormalCount());
        vo.setAbnormal(vo.getAbnormalCount() > 0);
        vo.setPoints(parsePoints(record.getPoints()));
        LocalDateTime createdAt = record.getCreatedAt();
        vo.setCreatedAt(createdAt == null ? null : createdAt.toString());
        return vo;
    }

    /** points 为 JSON 文本；解析失败时返回空列表并记录告警，绝不伪造点位 */
    private List<TempRecordVo.TempPointVo> parsePoints(String json) {
        if (!StringUtils.hasText(json)) {
            return Collections.emptyList();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<TempRecordVo.TempPointVo>>() {
            });
        } catch (Exception e) {
            log.warn("温控点位解析失败，按空处理 id 数据异常: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    private BigDecimal parseTemp(String value, String field) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            return new BigDecimal(value.trim());
        } catch (NumberFormatException e) {
            throw new BizException(field + "必须是数字");
        }
    }

    private LocalDate parseDate(String value, String field) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException e) {
            throw new BizException(field + "格式应为 yyyy-MM-dd");
        }
    }
}
