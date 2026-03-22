package com.yule.admin.dto.order.admin;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderAssignRequestDTO {

    private Long runnerId;
    private String remark;
}

