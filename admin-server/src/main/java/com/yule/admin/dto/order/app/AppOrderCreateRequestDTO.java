package com.yule.admin.dto.order.app;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AppOrderCreateRequestDTO {

    @NotBlank(message = "取件地址不能为空")
    private String pickupAddress;

    @NotBlank(message = "送达地址不能为空")
    private String deliveryAddress;

    private String pickupCode;
    private String goodsDesc;
    private Double weight;
    private String remark;

    @JsonProperty("isUrgent")
    private boolean urgent;

    @JsonProperty("isNight")
    private boolean night;

    private Double couponAmount;
    private Double budgetAmount;
    private Double baseFee;
    private Double urgentFee;
}

