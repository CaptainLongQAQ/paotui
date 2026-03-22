package com.yule.admin.dto.lottery.admin;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LotteryManualAdjustRequestDTO {

    private Long userId;

    private Integer pointsDelta;

    private String remark;
}
