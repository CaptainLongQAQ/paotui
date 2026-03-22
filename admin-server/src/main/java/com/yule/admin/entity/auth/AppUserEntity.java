package com.yule.admin.entity.auth;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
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
public class AppUserEntity {

    private Long id;
    private String userNo;
    private String nickname;
    private String avatarUrl;
    private String phone;
    private Integer gender;
    private Long campusId;
    private String userType;
    private Integer status;
    private String wechatOpenid;
    private String wechatUnionid;
    private Object lastLoginTime;

    public static AppUserEntity fromMap(Map<String, Object> source) {
        if (source == null) {
            return null;
        }
        return new AppUserEntity(
            toLong(source.get("id")),
            text(source.get("userNo")),
            text(source.get("nickname")),
            text(source.get("avatarUrl")),
            text(source.get("phone")),
            toInt(source.get("gender")),
            toLong(source.get("campusId")),
            text(source.get("userType")),
            toInt(source.get("status")),
            text(source.get("wechatOpenid")),
            text(source.get("wechatUnionid")),
            source.get("lastLoginTime")
        );
    }

    public Map<String, Object> toMap() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", id);
        result.put("userNo", userNo);
        result.put("nickname", nickname);
        result.put("avatarUrl", avatarUrl);
        result.put("phone", phone);
        result.put("gender", gender);
        result.put("campusId", campusId);
        result.put("userType", userType);
        result.put("status", status);
        result.put("wechatOpenid", wechatOpenid);
        result.put("wechatUnionid", wechatUnionid);
        result.put("lastLoginTime", lastLoginTime);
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
}
