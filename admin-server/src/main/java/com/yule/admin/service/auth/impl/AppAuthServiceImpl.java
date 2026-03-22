package com.yule.admin.service.auth.impl;

import com.yule.admin.common.BizException;
import com.yule.admin.dto.auth.AppBindPhoneRequestDTO;
import com.yule.admin.dto.auth.AppLoginResponseDTO;
import com.yule.admin.dto.auth.AppUserProfileDTO;
import com.yule.admin.dto.auth.AppWechatLoginRequestDTO;
import com.yule.admin.mapper.auth.AppAuthMapper;
import com.yule.admin.security.AppSession;
import com.yule.admin.security.AppTokenService;
import com.yule.admin.service.WeChatMiniAuthService;
import com.yule.admin.service.WeChatMiniAuthService.WechatSession;
import com.yule.admin.service.auth.AppAuthService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Service;

@Service
public class AppAuthServiceImpl implements AppAuthService {

    private final AppAuthMapper appAuthMapper;
    private final AppTokenService appTokenService;
    private final WeChatMiniAuthService weChatMiniAuthService;

    public AppAuthServiceImpl(AppAuthMapper appAuthMapper,
                              AppTokenService appTokenService,
                              WeChatMiniAuthService weChatMiniAuthService) {
        this.appAuthMapper = appAuthMapper;
        this.appTokenService = appTokenService;
        this.weChatMiniAuthService = weChatMiniAuthService;
    }

    @Override
    public AppLoginResponseDTO wechatLogin(AppWechatLoginRequestDTO request) {
        AppWechatLoginRequestDTO body = request == null ? new AppWechatLoginRequestDTO(null, null, null, null, null) : request;
        WechatSession wechatSession = weChatMiniAuthService.code2Session(body.code());

        Map<String, Object> user = findOrCreateUser(body, wechatSession);
        if (body.nickname() != null && !body.nickname().isBlank()) {
            user.put("nickname", body.nickname());
        }
        if (body.avatarUrl() != null && !body.avatarUrl().isBlank()) {
            user.put("avatarUrl", body.avatarUrl());
        }
        if (body.gender() != null) {
            user.put("gender", body.gender());
        }
        if (body.phone() != null && !body.phone().isBlank()) {
            user.put("phone", body.phone());
        }
        user.put("wechatOpenid", wechatSession.openId());
        if (wechatSession.unionId() != null && !wechatSession.unionId().isBlank()) {
            user.put("wechatUnionid", wechatSession.unionId());
        }
        user.put("lastLoginTime", LocalDateTime.now());
        user.put("updatedTime", LocalDateTime.now());
        appAuthMapper.updateUser(appAuthMapper.toLong(user.get("id")), user);

        Long userId = appAuthMapper.toLong(user.get("id"));
        ensureStarterCoupons(userId);
        ensureStarterMessages(userId);

        Long campusId = appAuthMapper.toLong(user.get("campusId"));
        Long schoolId = appAuthMapper.schoolIdByCampusId(campusId);
        AppSession session = new AppSession(
            userId,
            String.valueOf(user.get("nickname")),
            String.valueOf(user.get("phone")),
            schoolId,
            campusId
        );
        String token = appTokenService.createToken(session);
        return new AppLoginResponseDTO(token, userData(user));
    }

    @Override
    public AppUserProfileDTO bindPhone(Long userId, AppBindPhoneRequestDTO request) {
        Map<String, Object> user = appAuthMapper.findUserMapById(userId);
        String phone = request == null ? null : request.phone();
        if (phone == null || phone.isBlank()) {
            throw new BizException("手机号不能为空");
        }
        user.put("phone", phone);
        user.put("updatedTime", LocalDateTime.now());
        appAuthMapper.updateUser(userId, user);
        return userData(user);
    }

    @Override
    public AppUserProfileDTO me(Long userId) {
        Map<String, Object> user = appAuthMapper.findUserMapById(userId);
        ensureStarterCoupons(userId);
        ensureStarterMessages(userId);
        return userData(user);
    }

    @Override
    public void logout(String token) {
        if (token != null && !token.isBlank()) {
            appTokenService.remove(token);
        }
    }

    private Map<String, Object> findOrCreateUser(AppWechatLoginRequestDTO request, WechatSession wechatSession) {
        Map<String, Object> user = appAuthMapper.findActiveUserMapByOpenId(wechatSession.openId());
        if (user != null) {
            return user;
        }

        if (wechatSession.unionId() != null && !wechatSession.unionId().isBlank()) {
            user = appAuthMapper.findActiveUserMapByUnionId(wechatSession.unionId());
            if (user != null) {
                user.put("wechatOpenid", wechatSession.openId());
                return user;
            }
        }

        return appAuthMapper.insertRecord("usr_user", appAuthMapper.record(
            "userNo", appAuthMapper.nextCode("U"),
            "nickname", request.nickname() == null || request.nickname().isBlank() ? "微信用户" : request.nickname(),
            "avatarUrl", request.avatarUrl(),
            "phone", request.phone(),
            "gender", request.gender() == null ? 0 : request.gender(),
            "wechatOpenid", wechatSession.openId(),
            "wechatUnionid", wechatSession.unionId(),
            "campusId", null,
            "userType", "student",
            "status", 1,
            "lastLoginTime", LocalDateTime.now(),
            "createdTime", LocalDateTime.now(),
            "updatedTime", LocalDateTime.now(),
            "deleted", 0
        ));
    }

    private AppUserProfileDTO userData(Map<String, Object> user) {
        Long campusId = appAuthMapper.toLong(user.get("campusId"));
        Long schoolId = appAuthMapper.schoolIdByCampusId(campusId);
        Map<String, Object> campus = appAuthMapper.listCampuses().stream()
            .filter(item -> Objects.equals(appAuthMapper.toLong(item.get("id")), campusId))
            .findFirst()
            .orElse(null);
        Map<String, Object> school = appAuthMapper.schoolById(schoolId);
        return new AppUserProfileDTO(
            appAuthMapper.toLong(user.get("id")),
            stringValue(user.get("userNo")),
            stringValue(user.get("nickname")),
            stringValue(user.get("avatarUrl")),
            stringValue(user.get("phone")),
            appAuthMapper.toInt(user.get("gender")),
            campusId,
            stringValue(user.get("userType")),
            appAuthMapper.toInt(user.get("status")),
            user.get("lastLoginTime"),
            schoolId,
            school == null ? null : stringValue(school.get("schoolName")),
            campus == null ? null : stringValue(campus.get("campusName")),
            schoolId != null && campusId != null,
            resolveRunnerStatus(appAuthMapper.toLong(user.get("id")))
        );
    }

    private String resolveRunnerStatus(Long userId) {
        Map<String, Object> runnerProfile = appAuthMapper.listRunners().stream()
            .filter(item -> active(item))
            .filter(item -> Objects.equals(appAuthMapper.toLong(item.get("userId")), userId))
            .findFirst()
            .orElse(null);
        if (runnerProfile != null && appAuthMapper.toInt(runnerProfile.get("authStatus")) == 1) {
            return "APPROVED";
        }
        Map<String, Object> apply = appAuthMapper.listRunnerApplies().stream()
            .filter(item -> !Integer.valueOf(1).equals(appAuthMapper.toInt(item.get("deleted"))))
            .filter(item -> Objects.equals(appAuthMapper.toLong(item.get("userId")), userId))
            .reduce((left, right) -> right)
            .orElse(null);
        if (apply == null) {
            return "NOT_APPLIED";
        }
        return switch (appAuthMapper.toInt(apply.get("status"))) {
            case 1 -> "APPROVED";
            case 2 -> "REJECTED";
            default -> "PENDING";
        };
    }

    private void ensureStarterCoupons(Long userId) {
        List<Map<String, Object>> exists = appAuthMapper.listTable("mkt_user_coupon").stream()
            .filter(item -> Objects.equals(appAuthMapper.toLong(item.get("userId")), userId))
            .toList();
        if (!exists.isEmpty()) {
            return;
        }
        Map<String, Object> template = appAuthMapper.listCouponTemplates().stream()
            .filter(this::active)
            .findFirst()
            .orElse(null);
        if (template == null) {
            return;
        }
        LocalDateTime expireTime = appAuthMapper.toLocalDateTime(template.get("validEndTime"));
        if (expireTime == null) {
            expireTime = LocalDateTime.now().plusDays(30);
        }
        appAuthMapper.insertRecord("mkt_user_coupon", appAuthMapper.record(
            "couponTemplateId", template.get("id"),
            "userId", userId,
            "couponCode", appAuthMapper.nextCode("CPN"),
            "status", 0,
            "receiveTime", LocalDateTime.now(),
            "useTime", null,
            "expireTime", expireTime,
            "orderId", null,
            "createdTime", LocalDateTime.now(),
            "updatedTime", LocalDateTime.now()
        ));
    }

    private void ensureStarterMessages(Long userId) {
        List<Map<String, Object>> exists = appAuthMapper.listTable("sys_message").stream()
            .filter(item -> Objects.equals(appAuthMapper.toLong(item.get("receiverUserId")), userId))
            .toList();
        if (!exists.isEmpty()) {
            return;
        }
        appAuthMapper.insertRecord("sys_message", appAuthMapper.record(
            "receiverUserId", userId,
            "receiverRole", "student",
            "messageType", "公告",
            "title", "欢迎使用校园跑腿",
            "content", "登录后可使用首页、下单、订单、跑腿员和个人中心等功能。",
            "bizId", null,
            "bizType", null,
            "readStatus", 0,
            "readTime", null,
            "createdTime", LocalDateTime.now()
        ));
    }

    private boolean active(Map<String, Object> item) {
        Integer status = appAuthMapper.toInt(item.get("status"));
        Integer deleted = appAuthMapper.toInt(item.get("deleted"));
        return (status == null || status == 1) && (deleted == null || deleted == 0);
    }

    private String stringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}

