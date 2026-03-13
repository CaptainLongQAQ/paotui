package com.yule.admin.security;

import java.util.List;

public record AdminSession(Long adminId,
                           String username,
                           String nickname,
                           List<String> roleCodes,
                           boolean superAdmin,
                           Long schoolId) {
}
