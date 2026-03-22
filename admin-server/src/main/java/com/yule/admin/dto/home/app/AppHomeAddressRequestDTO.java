package com.yule.admin.dto.home.app;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AppHomeAddressRequestDTO {

    @NotBlank(message = "联系人不能为空")
    private String name;

    @NotBlank(message = "手机号不能为空")
    private String phone;

    @NotBlank(message = "楼栋不能为空")
    private String building;

    @NotBlank(message = "详细地址不能为空")
    private String detail;

    private String tag;

    private Long campusId;

    public String name() {
        return getName();
    }

    public String phone() {
        return getPhone();
    }

    public String building() {
        return getBuilding();
    }

    public String detail() {
        return getDetail();
    }

    public String tag() {
        return getTag();
    }

    public Long campusId() {
        return getCampusId();
    }
}
