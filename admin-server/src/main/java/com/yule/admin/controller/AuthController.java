package com.yule.admin.controller;

import com.yule.admin.common.ApiResponse;
import com.yule.admin.common.BizException;
import com.yule.admin.security.AdminSession;
import com.yule.admin.security.AdminTokenService;
import com.yule.admin.store.InMemoryDataStore;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/auth")
@Validated
public class AuthController extends BaseAdminController {

    private final InMemoryDataStore store;
    private final AdminTokenService adminTokenService;

    public AuthController(InMemoryDataStore store, AdminTokenService adminTokenService) {
        this.store = store;
        this.adminTokenService = adminTokenService;
    }

    @PostMapping("/login")
    public ApiResponse<Map<String, Object>> login(@RequestBody LoginRequest request) {
        Map<String, Object> admin = store.listAdmins().stream()
            .filter(item -> request.username().equals(item.get("username")))
            .findFirst()
            .orElse(null);
        if (admin == null) {
            store.addLoginLog(null, request.username(), false, "账号不存在");
            throw new BizException(400, "账号或密码错误");
        }
        if (!request.password().equals(String.valueOf(admin.get("password")))) {
            store.addLoginLog(store.toLong(admin.get("id")), request.username(), false, "密码错误");
            throw new BizException(400, "账号或密码错误");
        }
        if (store.toInt(admin.get("status")) != 1) {
            store.addLoginLog(store.toLong(admin.get("id")), request.username(), false, "账号已禁用");
            throw new BizException(400, "账号已禁用");
        }

        admin.put("lastLoginTime", LocalDateTime.now());
        admin.put("updatedTime", LocalDateTime.now());
        store.updateRecord("sys_admin", store.toLong(admin.get("id")), admin);

        Long adminId = store.toLong(admin.get("id"));
        List<String> roleCodes = store.roleCodesByAdminId(adminId);
        boolean superAdmin = roleCodes.contains("SUPER_ADMIN");
        Long schoolId = superAdmin ? null : store.toLong(admin.get("schoolId"));
        if (!superAdmin && schoolId == null) {
            schoolId = store.listSchools().stream()
                .map(item -> store.toLong(item.get("id")))
                .findFirst()
                .orElse(null);
        }

        AdminSession session = new AdminSession(
            adminId,
            String.valueOf(admin.get("username")),
            String.valueOf(admin.get("nickname")),
            roleCodes,
            superAdmin,
            schoolId
        );
        String token = adminTokenService.createToken(session);
        store.addLoginLog(adminId, request.username(), true, null);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("token", token);
        data.put("userInfo", meData(admin, roleCodes, superAdmin, schoolId));
        return ApiResponse.success(data);
    }

    @GetMapping("/me")
    public ApiResponse<Map<String, Object>> me(HttpServletRequest request) {
        AdminSession session = currentSession(request);
        Map<String, Object> admin = store.getById("sys_admin", session.adminId(), "管理员");
        return ApiResponse.success(meData(admin, session.roleCodes(), session.superAdmin(), session.schoolId()));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(HttpServletRequest request) {
        Object token = request.getAttribute("CURRENT_ADMIN_TOKEN");
        if (token != null) {
            adminTokenService.remove(String.valueOf(token));
        }
        return ApiResponse.success(null);
    }

    @PutMapping("/password")
    public ApiResponse<Void> updatePassword(HttpServletRequest request, @RequestBody UpdatePasswordRequest body) {
        Map<String, Object> admin = store.getById("sys_admin", currentAdminId(request), "管理员");
        if (!String.valueOf(admin.get("password")).equals(body.oldPassword())) {
            throw new BizException("原密码错误");
        }
        admin.put("password", body.newPassword());
        admin.put("updatedTime", LocalDateTime.now());
        store.updateRecord("sys_admin", store.toLong(admin.get("id")), admin);
        store.addOperLog(currentAdminId(request), "登录与权限", "UPDATE_PASSWORD", "/api/admin/auth/password", body.usernameMasked(), true, null);
        return ApiResponse.success(null);
    }

    private Map<String, Object> meData(Map<String, Object> admin, List<String> roleCodes, boolean superAdmin, Long schoolId) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", admin.get("id"));
        result.put("username", admin.get("username"));
        result.put("nickname", admin.get("nickname"));
        result.put("phone", admin.get("phone"));
        result.put("email", admin.get("email"));
        result.put("roleCodes", roleCodes);
        result.put("menus", store.menuListByAdminId(store.toLong(admin.get("id"))));
        result.put("superAdmin", superAdmin);
        result.put("schoolId", schoolId);
        Map<String, Object> school = store.schoolById(schoolId);
        result.put("schoolName", school == null ? null : school.get("schoolName"));
        return result;
    }

    public record LoginRequest(@NotBlank(message = "用户名不能为空") String username,
                               @NotBlank(message = "密码不能为空") String password) {
    }

    public record UpdatePasswordRequest(@NotBlank(message = "原密码不能为空") String oldPassword,
                                        @NotBlank(message = "新密码不能为空") String newPassword) {
        public String usernameMasked() {
            return "password updated";
        }
    }
}
