package com.yule.admin.security;

public record AppSession(Long userId,
                         String nickname,
                         String phone,
                         Long schoolId,
                         Long campusId) {
}
