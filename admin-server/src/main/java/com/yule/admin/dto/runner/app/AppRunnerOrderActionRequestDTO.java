package com.yule.admin.dto.runner.app;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AppRunnerOrderActionRequestDTO {

    private String proofImg;

    private String remark;

    public String proofImg() {
        return getProofImg();
    }

    public String remark() {
        return getRemark();
    }
}
