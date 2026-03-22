package com.yule.admin.dto.home.app;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AppHomeUpdateProfileRequestDTO {

    private String nickname;

    private String phone;

    private Integer gender;

    private String avatarUrl;

    private Long campusId;

    public String nickname() {
        return getNickname();
    }

    public String phone() {
        return getPhone();
    }

    public Integer gender() {
        return getGender();
    }

    public String avatarUrl() {
        return getAvatarUrl();
    }

    public Long campusId() {
        return getCampusId();
    }
}
