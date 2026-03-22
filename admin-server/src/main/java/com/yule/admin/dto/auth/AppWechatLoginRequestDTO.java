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
public class AppWechatLoginRequestDTO {

    private String code;
    private String phone;
    private String nickname;
    private String avatarUrl;
    private Integer gender;
}
