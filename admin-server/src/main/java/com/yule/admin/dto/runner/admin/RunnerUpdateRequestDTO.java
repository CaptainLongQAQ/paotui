package com.yule.admin.dto.runner.admin;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RunnerUpdateRequestDTO {

    private Long schoolId;
    private Long campusId;
    private String nickname;
    private String phone;
    private Integer status;
    private Integer serviceStatus;
    private Integer creditScore;
    private Integer maxProcessingCount;
}
