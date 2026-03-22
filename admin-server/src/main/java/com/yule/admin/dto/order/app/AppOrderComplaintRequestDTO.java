package com.yule.admin.dto.order.app;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AppOrderComplaintRequestDTO {

    private Long orderId;
    private String type;
    private String reason;
    private String imgUrls;
}

