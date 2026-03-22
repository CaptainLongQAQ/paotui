package com.yule.admin.dto.runner.admin;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RunnerPunishRequestDTO {

    private String punishType;
    private Integer scoreDelta;
    private Double amount;
    private String remark;
}

