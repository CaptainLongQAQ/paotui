package com.yule.admin.controller;

import com.yule.admin.common.ApiResponse;
import com.yule.admin.dto.auth.AdminCaptchaDTO;
import com.yule.admin.dto.auth.AdminLoginRequestDTO;
import com.yule.admin.dto.auth.AdminLoginResponseDTO;
import com.yule.admin.dto.auth.AdminMeDTO;
import com.yule.admin.dto.auth.AdminUpdatePasswordDTO;
import com.yule.admin.security.AdminSession;
import com.yule.admin.service.auth.AdminAuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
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

    private final AdminAuthService adminAuthService;

    public AuthController(AdminAuthService adminAuthService) {
        this.adminAuthService = adminAuthService;
    }

    @GetMapping("/captcha")
    public ApiResponse<AdminCaptchaDTO> captcha() {
        return ApiResponse.success(adminAuthService.captcha());
    }

    @PostMapping("/login")
    public ApiResponse<AdminLoginResponseDTO> login(@Valid @RequestBody AdminLoginRequestDTO request) {
        return ApiResponse.success(adminAuthService.login(request));
    }

    @GetMapping("/me")
    public ApiResponse<AdminMeDTO> me(HttpServletRequest request) {
        AdminSession session = currentSession(request);
        return ApiResponse.success(adminAuthService.me(session));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(HttpServletRequest request) {
        Object token = request.getAttribute("CURRENT_ADMIN_TOKEN");
        adminAuthService.logout(token == null ? null : String.valueOf(token));
        return ApiResponse.success(null);
    }

    @PutMapping("/password")
    public ApiResponse<Void> updatePassword(HttpServletRequest request, @Valid @RequestBody AdminUpdatePasswordDTO body) {
        adminAuthService.updatePassword(currentSession(request), body, request.getRequestURI());
        return ApiResponse.success(null);
    }
}

