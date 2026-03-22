package com.yule.admin.service.auth;

import com.yule.admin.dto.auth.AdminCaptchaDTO;
import com.yule.admin.dto.auth.AdminLoginRequestDTO;
import com.yule.admin.dto.auth.AdminLoginResponseDTO;
import com.yule.admin.dto.auth.AdminMeDTO;
import com.yule.admin.dto.auth.AdminUpdatePasswordDTO;
import com.yule.admin.security.AdminSession;

public interface AdminAuthService {

    AdminCaptchaDTO captcha();

    AdminLoginResponseDTO login(AdminLoginRequestDTO request);

    AdminMeDTO me(AdminSession session);

    void logout(String token);

    void updatePassword(AdminSession session, AdminUpdatePasswordDTO request, String requestUri);
}

