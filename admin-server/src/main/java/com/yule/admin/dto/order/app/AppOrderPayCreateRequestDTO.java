package com.yule.admin.dto.order.app;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AppOrderPayCreateRequestDTO {

    private Long orderId;
    private String payChannel;
}

