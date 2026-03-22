package com.yule.admin.controller;

import com.yule.admin.common.ApiResponse;
import com.yule.admin.dto.auth.AppBindPhoneRequestDTO;
import com.yule.admin.dto.auth.AppLoginResponseDTO;
import com.yule.admin.dto.auth.AppUserProfileDTO;
import com.yule.admin.dto.auth.AppWechatLoginRequestDTO;
import com.yule.admin.service.auth.AppAuthService;
import jakarta.servlet.http.HttpServletRequest;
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

    private final AppAuthService appAuthService;

    public AppAuthController(AppAuthService appAuthService) {
        this.appAuthService = appAuthService;
    }

    @PostMapping("/wechat-login")
    public ApiResponse<AppLoginResponseDTO> wechatLogin(@RequestBody(required = false) AppWechatLoginRequestDTO request) {
        return ApiResponse.success(appAuthService.wechatLogin(request));
    }

    @PostMapping("/bind-phone")
    public ApiResponse<AppUserProfileDTO> bindPhone(HttpServletRequest request, @RequestBody AppBindPhoneRequestDTO body) {
        return ApiResponse.success(appAuthService.bindPhone(currentUserId(request), body));
    }

    @GetMapping("/me")
    public ApiResponse<AppUserProfileDTO> me(HttpServletRequest request) {
        return ApiResponse.success(appAuthService.me(currentUserId(request)));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(HttpServletRequest request) {
        Object token = request.getAttribute("CURRENT_APP_TOKEN");
        appAuthService.logout(token == null ? null : String.valueOf(token));
        return ApiResponse.success(null);
    }
}

