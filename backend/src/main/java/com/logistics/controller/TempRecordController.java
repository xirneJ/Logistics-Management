package com.logistics.controller;

import com.logistics.common.PageResult;
import com.logistics.common.R;
import com.logistics.service.TempRecordService;
import com.logistics.vo.TempRecordVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 温控记录接口（只读）。
 * 数据来源：temp_record 表历史记录，非实时传感器采集。
 */
@Tag(name = "温控记录")
@RestController
@RequestMapping("/api/v1/temp-records")
@RequiredArgsConstructor
public class TempRecordController {

    private final TempRecordService tempRecordService;

    @Operation(summary = "温控记录分页查询（支持对象类型/编号/温区/温度范围/异常/日期筛选）")
    @GetMapping
    public R<PageResult<TempRecordVo>> page(@RequestParam(defaultValue = "1") int page,
                                            @RequestParam(defaultValue = "20") int size,
                                            @RequestParam(required = false) String targetType,
                                            @RequestParam(required = false) String targetId,
                                            @RequestParam(required = false) String tempZone,
                                            @RequestParam(required = false) String minTemp,
                                            @RequestParam(required = false) String maxTemp,
                                            @RequestParam(required = false) Boolean abnormalOnly,
                                            @RequestParam(required = false) String startDate,
                                            @RequestParam(required = false) String endDate) {
        return R.ok(tempRecordService.page(page, size, targetType, targetId, tempZone,
                minTemp, maxTemp, abnormalOnly, startDate, endDate));
    }

    @Operation(summary = "温控记录详情（含温度点位序列，用于趋势图）")
    @GetMapping("/{id}")
    public R<TempRecordVo> detail(@PathVariable String id) {
        return R.ok(tempRecordService.detail(id));
    }
}
