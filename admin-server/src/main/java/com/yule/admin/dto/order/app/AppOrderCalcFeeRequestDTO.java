package com.yule.admin.dto.order.app;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AppOrderCalcFeeRequestDTO {

    private String serviceType;
    private Double weight;

    @JsonProperty("isUrgent")
    private boolean urgent;

    @JsonProperty("isNight")
    private boolean night;

    private Double couponAmount;
    private Double baseFee;
    private Double urgentFee;
}

