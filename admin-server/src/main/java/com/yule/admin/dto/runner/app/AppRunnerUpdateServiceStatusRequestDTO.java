package com.yule.admin.dto.runner.app;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AppRunnerUpdateServiceStatusRequestDTO {

    private String serviceStatus;

    public String serviceStatus() {
        return getServiceStatus();
    }
}
