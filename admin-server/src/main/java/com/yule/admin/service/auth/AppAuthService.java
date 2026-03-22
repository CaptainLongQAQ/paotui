package com.yule.admin.service.auth;

import com.yule.admin.dto.auth.AppBindPhoneRequestDTO;
import com.yule.admin.dto.auth.AppLoginResponseDTO;
import com.yule.admin.dto.auth.AppUserProfileDTO;
import com.yule.admin.dto.auth.AppWechatLoginRequestDTO;

public interface AppAuthService {

    AppLoginResponseDTO wechatLogin(AppWechatLoginRequestDTO request);

    AppUserProfileDTO bindPhone(Long userId, AppBindPhoneRequestDTO request);

    AppUserProfileDTO me(Long userId);

    void logout(String token);
}

