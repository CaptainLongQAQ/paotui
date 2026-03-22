package com.yule.admin.dto.finance.admin;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FinanceRejectWithdrawRequestDTO {

    private String rejectReason;
}

