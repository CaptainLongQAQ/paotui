package com.yule.admin.dto.runner.app;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AppRunnerApplyRequestDTO {

    @NotBlank(message = "真实姓名不能为空")
    private String realName;

    @NotBlank(message = "手机号不能为空")
    private String phone;

    @NotBlank(message = "身份证号不能为空")
    private String idCard;

    private String studentNo;

    private Long campusId;

    private String avatarImg;

    private String studentCardImg;

    public String realName() {
        return getRealName();
    }

    public String phone() {
        return getPhone();
    }

    public String idCard() {
        return getIdCard();
    }

    public String studentNo() {
        return getStudentNo();
    }

    public Long campusId() {
        return getCampusId();
    }

    public String avatarImg() {
        return getAvatarImg();
    }

    public String studentCardImg() {
        return getStudentCardImg();
    }
}
