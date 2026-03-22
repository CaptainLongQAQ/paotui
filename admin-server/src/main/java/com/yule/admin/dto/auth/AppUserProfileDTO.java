package com.yule.admin.dto.auth;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(fluent = true)
@JsonAutoDetect(fieldVisibility = JsonAutoDetect.Visibility.ANY)
public class AppUserProfileDTO {

    private Long id;
    private String userNo;
    private String nickname;
    private String avatarUrl;
    private String phone;
    private Integer gender;
    private Long campusId;
    private String userType;
    private Integer status;
    private Object lastLoginTime;
    private Long schoolId;
    private String schoolName;
    private String campusName;
    private boolean selectionCompleted;
    private String runnerStatus;
}
