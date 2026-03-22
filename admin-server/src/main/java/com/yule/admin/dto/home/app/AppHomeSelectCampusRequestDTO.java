package com.yule.admin.dto.home.app;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AppHomeSelectCampusRequestDTO {

    private Long schoolId;

    private Long campusId;

    public Long schoolId() {
        return getSchoolId();
    }

    public Long campusId() {
        return getCampusId();
    }
}
