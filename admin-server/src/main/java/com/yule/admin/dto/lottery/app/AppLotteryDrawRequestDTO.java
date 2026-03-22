package com.yule.admin.dto.lottery.app;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AppLotteryDrawRequestDTO {

    private Long activityId;
    private String requestId;
}

