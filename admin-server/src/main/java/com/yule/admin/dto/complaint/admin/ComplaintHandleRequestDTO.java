package com.yule.admin.dto.complaint.admin;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ComplaintHandleRequestDTO {

    private Integer status;
    private String responsibilityType;
    private String resultDesc;
    private Double compensationAmount;
    private Double refundAmount;
}

