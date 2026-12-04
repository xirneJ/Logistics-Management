package com.logistics.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单请求对象
 */
public class OrderDto {

    @Data
    public static class CreateRequest {
        private String customerId;
        private String customerName;
        private String goodsId;

        @NotBlank(message = "货物名称不能为空")
        private String goodsName;

        private String category = "普通包裹";

        @NotNull(message = "重量不能为空")
        @DecimalMin(value = "0.01", message = "重量必须大于 0")
        private BigDecimal weightKg;

        private BigDecimal volumeM3;
        private Integer quantity = 1;
        private String unit = "件";
        private BigDecimal goodsValue = BigDecimal.ZERO;
        private String fragility = "normal";
        private String tempZone = "cold";

        private String senderName;
        private String senderPhone;
        private String fromAddress;
        private String receiverName;
        private String receiverPhone;
        private String toAddress;
        private String fromCity;
        private String toCity;

        private String warehouseId;
        private String urgency = "普件";
        private LocalDateTime appointTime;
        private LocalDateTime eta;
        private String remark;
        private String vehicleKey;
        private String vehicleId;
    }

    @Data
    public static class UpdateRequest {
        private String goodsName;
        private String category;
        private BigDecimal weightKg;
        private BigDecimal volumeM3;
        private Integer quantity;
        private String unit;
        private BigDecimal goodsValue;
        private String fragility;
        private String warehouseId;
        private String urgency;
        private LocalDateTime appointTime;
        private LocalDateTime eta;
        private String remark;
        private String receiverName;
        private String receiverPhone;
        private String toAddress;
    }

    @Data
    public static class StatusRequest {
        @NotBlank(message = "目标状态不能为空")
        private String status;
        private String remark;
    }

    @Data
    public static class AssignRequest {
        private String warehouseId;
        private String courierId;
        private String vehicleId;
        private String routeId;
    }
}
