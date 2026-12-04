package com.logistics.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 智能选车请求对象
 */
public class VehicleDto {

    @Data
    public static class RecommendRequest {
        @NotBlank(message = "货物类型不能为空")
        private String cargoType;

        @NotNull(message = "重量不能为空")
        @DecimalMin(value = "0.01", message = "重量必须大于 0")
        private BigDecimal weightKg;

        /** 体积（立方米），或通过长宽高（厘米）换算 */
        private BigDecimal volumeM3;
        private BigDecimal lengthCm;
        private BigDecimal widthCm;
        private BigDecimal heightCm;

        private BigDecimal valueYuan = BigDecimal.ZERO;
        /** normal/low/mid/high/extreme */
        private String fragility = "normal";
        /** shock/moisture/tilt/temp/space/careful */
        private List<String> protection;
        /** 是否必须冷链（生鲜/医药自动要求） */
        private Boolean needCold = false;
        private String from = "成都市";
        private String to = "成都市";
        /** 安全模式：优先降低破损风险 */
        private Boolean safeMode = true;
    }

    @Data
    public static class SelectRequest extends RecommendRequest {
        @NotBlank(message = "必须选择车辆")
        private String vehicleKey;
        /** 是否同时保存为运输方案 */
        private Boolean saveAsPlan = false;
        private String planName;
        /** 是否直接创建物流订单 */
        private Boolean createOrder = false;
        private String goodsName;
        private String receiverName;
        private String receiverPhone;
        private String toAddress;
        private String remark;
    }
}
