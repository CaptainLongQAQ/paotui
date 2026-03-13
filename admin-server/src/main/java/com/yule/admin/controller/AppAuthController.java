package com.yule.admin.controller;

import com.yule.admin.common.ApiResponse;
import com.yule.admin.common.BizException;
import com.yule.admin.security.AppSession;
import com.yule.admin.security.AppTokenService;
import com.yule.admin.service.WeChatMiniAuthService;
import com.yule.admin.service.WeChatMiniAuthService.WechatSession;
import com.yule.admin.store.InMemoryDataStore;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/app/auth")
@Validated
public class AppAuthController extends BaseAppController {

    private final InMemoryDataStore store;
    private final AppTokenService appTokenService;
    private final WeChatMiniAuthService weChatMiniAuthService;

    public AppAuthController(InMemoryDataStore store,
                             AppTokenService appTokenService,
                             WeChatMiniAuthService weChatMiniAuthService) {
        this.store = store;
        this.appTokenService = appTokenService;
        this.weChatMiniAuthService = weChatMiniAuthService;
    }

    @PostMapping("/wechat-login")
    public ApiResponse<Map<String, Object>> wechatLogin(@RequestBody(required = false) WechatLoginRequest request) {
        WechatLoginRequest body = request == null ? new WechatLoginRequest(null, null, null, null, null) : request;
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
        store.updateRecord("usr_user", store.toLong(user.get("id")), user);

        ensureStarterCoupons(store.toLong(user.get("id")));
        ensureStarterMessages(store.toLong(user.get("id")));

        Long campusId = store.toLong(user.get("campusId"));
        Long schoolId = store.schoolIdByCampusId(campusId);
        AppSession session = new AppSession(
            store.toLong(user.get("id")),
            String.valueOf(user.get("nickname")),
            String.valueOf(user.get("phone")),
            schoolId,
            campusId
        );
        String token = appTokenService.createToken(session);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("token", token);
        data.put("userInfo", userData(user));
        return ApiResponse.success(data);
    }

    @PostMapping("/bind-phone")
    public ApiResponse<Map<String, Object>> bindPhone(HttpServletRequest request, @RequestBody BindPhoneRequest body) {
        Map<String, Object> user = currentUser(request, store);
        String phone = body == null ? null : body.phone();
        if (phone == null || phone.isBlank()) {
            throw new BizException("手机号不能为空");
        }
        user.put("phone", phone);
        user.put("updatedTime", LocalDateTime.now());
        store.updateRecord("usr_user", currentUserId(request), user);
        return ApiResponse.success(userData(user));
    }

    @GetMapping("/me")
    public ApiResponse<Map<String, Object>> me(HttpServletRequest request) {
        Map<String, Object> user = currentUser(request, store);
        ensureStarterCoupons(currentUserId(request));
        ensureStarterMessages(currentUserId(request));
        return ApiResponse.success(userData(user));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(HttpServletRequest request) {
        Object token = request.getAttribute("CURRENT_APP_TOKEN");
        if (token != null) {
            appTokenService.remove(String.valueOf(token));
        }
        return ApiResponse.success(null);
    }

    private Map<String, Object> findOrCreateUser(WechatLoginRequest request, WechatSession wechatSession) {
        Map<String, Object> user = store.listUsers().stream()
            .filter(item -> active(item, store))
            .filter(item -> Objects.equals(String.valueOf(item.get("wechatOpenid")), wechatSession.openId()))
            .findFirst()
            .orElse(null);
        if (user != null) {
            return user;
        }

        if (wechatSession.unionId() != null && !wechatSession.unionId().isBlank()) {
            user = store.listUsers().stream()
                .filter(item -> active(item, store))
                .filter(item -> Objects.equals(String.valueOf(item.get("wechatUnionid")), wechatSession.unionId()))
                .findFirst()
                .orElse(null);
            if (user != null) {
                user.put("wechatOpenid", wechatSession.openId());
                return user;
            }
        }

        return store.insertRecord("usr_user", store.record(
            "userNo", store.nextCode("U"),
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

    private Map<String, Object> userData(Map<String, Object> user) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", user.get("id"));
        data.put("userNo", user.get("userNo"));
        data.put("nickname", user.get("nickname"));
        data.put("avatarUrl", user.get("avatarUrl"));
        data.put("phone", user.get("phone"));
        data.put("gender", user.get("gender"));
        data.put("campusId", user.get("campusId"));
        data.put("userType", user.get("userType"));
        data.put("status", user.get("status"));
        data.put("lastLoginTime", user.get("lastLoginTime"));

        Long campusId = store.toLong(user.get("campusId"));
        Long schoolId = store.schoolIdByCampusId(campusId);
        Map<String, Object> campus = store.listCampuses().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("id")), campusId))
            .findFirst()
            .orElse(null);
        Map<String, Object> school = store.schoolById(schoolId);
        data.put("schoolId", schoolId);
        data.put("schoolName", school == null ? null : school.get("schoolName"));
        data.put("campusName", campus == null ? null : campus.get("campusName"));
        data.put("selectionCompleted", schoolId != null && campusId != null);
        data.put("runnerStatus", resolveRunnerStatus(store.toLong(user.get("id"))));
        return data;
    }

    private String resolveRunnerStatus(Long userId) {
        Map<String, Object> runnerProfile = store.listRunners().stream()
            .filter(item -> active(item, store))
            .filter(item -> Objects.equals(store.toLong(item.get("userId")), userId))
            .findFirst()
            .orElse(null);
        if (runnerProfile != null && store.toInt(runnerProfile.get("authStatus")) == 1) {
            return "APPROVED";
        }
        Map<String, Object> apply = store.listRunnerApplies().stream()
            .filter(item -> !Integer.valueOf(1).equals(store.toInt(item.get("deleted"))))
            .filter(item -> Objects.equals(store.toLong(item.get("userId")), userId))
            .reduce((left, right) -> right)
            .orElse(null);
        if (apply == null) {
            return "NOT_APPLIED";
        }
        return switch (store.toInt(apply.get("status"))) {
            case 1 -> "APPROVED";
            case 2 -> "REJECTED";
            default -> "PENDING";
        };
    }

    private void ensureStarterCoupons(Long userId) {
        List<Map<String, Object>> exists = store.listTable("mkt_user_coupon").stream()
            .filter(item -> Objects.equals(store.toLong(item.get("userId")), userId))
            .toList();
        if (!exists.isEmpty()) {
            return;
        }
        Map<String, Object> template = store.listCouponTemplates().stream()
            .filter(item -> active(item, store))
            .findFirst()
            .orElse(null);
        if (template == null) {
            return;
        }
        LocalDateTime expireTime = store.toLocalDateTime(template.get("validEndTime"));
        if (expireTime == null) {
            expireTime = LocalDateTime.now().plusDays(30);
        }
        store.insertRecord("mkt_user_coupon", store.record(
            "couponTemplateId", template.get("id"),
            "userId", userId,
            "couponCode", store.nextCode("CPN"),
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
        List<Map<String, Object>> exists = store.listTable("sys_message").stream()
            .filter(item -> Objects.equals(store.toLong(item.get("receiverUserId")), userId))
            .toList();
        if (!exists.isEmpty()) {
            return;
        }
        store.insertRecord("sys_message", store.record(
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

    public record WechatLoginRequest(String code, String phone, String nickname, String avatarUrl, Integer gender) {
    }

    public record BindPhoneRequest(String phone) {
    }
}
