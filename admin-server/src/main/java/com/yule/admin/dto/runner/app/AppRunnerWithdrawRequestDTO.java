package com.yule.admin.dto.runner.app;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AppRunnerWithdrawRequestDTO {

    private Double amount;

    public Double amount() {
        return getAmount();
    }
}
