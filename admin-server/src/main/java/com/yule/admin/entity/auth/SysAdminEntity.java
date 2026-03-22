package com.yule.admin.entity.auth;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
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
public class SysAdminEntity {

    private Long id;
    private String username;
    private String password;
    private String nickname;
    private String phone;
    private String email;
    private Integer status;
    private Long schoolId;
    private LocalDateTime lastLoginTime;
    private LocalDateTime updatedTime;
    private String remark;

    public static SysAdminEntity fromMap(Map<String, Object> source) {
        if (source == null) {
            return null;
        }
        return new SysAdminEntity(
            toLong(source.get("id")),
            text(source.get("username")),
            text(source.get("password")),
            text(source.get("nickname")),
            text(source.get("phone")),
            text(source.get("email")),
            toInt(source.get("status")),
            toLong(source.get("schoolId")),
            toLocalDateTime(source.get("lastLoginTime")),
            toLocalDateTime(source.get("updatedTime")),
            text(source.get("remark"))
        );
    }

    public Map<String, Object> toMap() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", id);
        result.put("username", username);
        result.put("password", password);
        result.put("nickname", nickname);
        result.put("phone", phone);
        result.put("email", email);
        result.put("status", status);
        result.put("schoolId", schoolId);
        result.put("lastLoginTime", lastLoginTime);
        result.put("updatedTime", updatedTime);
        result.put("remark", remark);
        return result;
    }

    private static String text(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static Long toLong(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static Integer toInt(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(value));
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static LocalDateTime toLocalDateTime(Object value) {
        if (value instanceof LocalDateTime time) {
            return time;
        }
        return null;
    }
}
