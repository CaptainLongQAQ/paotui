package com.yule.admin.dto.auth;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(fluent = true)
@JsonAutoDetect(fieldVisibility = JsonAutoDetect.Visibility.ANY)
public class AdminMeDTO {

    private Long id;
    private String username;
    private String nickname;
    private String phone;
    private String email;
    private List<String> roleCodes;
    private List<Map<String, Object>> menus;
    private boolean superAdmin;
    private Long schoolId;
    private String schoolName;
}
