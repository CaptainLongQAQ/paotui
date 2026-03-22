package com.yule.admin.dto.system;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(fluent = true)
@JsonAutoDetect(fieldVisibility = JsonAutoDetect.Visibility.ANY)
public class AdminCreateRequestDTO {

    private String username;
    private String password;
    private String nickname;
    private String phone;
    private String email;
    private String remark;
    private Long schoolId;
    private Integer status;
    private List<Long> roleIds;
}
