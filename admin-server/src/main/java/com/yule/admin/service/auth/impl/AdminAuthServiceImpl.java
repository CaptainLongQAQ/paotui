package com.yule.admin.service.auth.impl;

import com.yule.admin.common.BizException;
import com.yule.admin.dto.auth.AdminCaptchaDTO;
import com.yule.admin.dto.auth.AdminLoginRequestDTO;
import com.yule.admin.dto.auth.AdminLoginResponseDTO;
import com.yule.admin.dto.auth.AdminMeDTO;
import com.yule.admin.dto.auth.AdminUpdatePasswordDTO;
import com.yule.admin.entity.auth.SysAdminEntity;
import com.yule.admin.mapper.auth.AdminAuthMapper;
import com.yule.admin.security.AdminSession;
import com.yule.admin.security.AdminTokenService;
import com.yule.admin.service.auth.AdminAuthService;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ThreadLocalRandom;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import org.springframework.stereotype.Service;

@Service
public class AdminAuthServiceImpl implements AdminAuthService {

    private static final int CAPTCHA_EXPIRE_SECONDS = 120;
    private static final String CAPTCHA_CHARS = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";

    private final AdminAuthMapper adminAuthMapper;
    private final AdminTokenService adminTokenService;
    private final ConcurrentMap<String, CaptchaEntry> captchaCache = new ConcurrentHashMap<>();

    public AdminAuthServiceImpl(AdminAuthMapper adminAuthMapper, AdminTokenService adminTokenService) {
        this.adminAuthMapper = adminAuthMapper;
        this.adminTokenService = adminTokenService;
    }

    @Override
    public AdminCaptchaDTO captcha() {
        cleanupExpiredCaptcha();
        String captchaId = UUID.randomUUID().toString().replace("-", "");
        String captchaCode = randomCaptchaCode(4);
        captchaCache.put(captchaId, new CaptchaEntry(captchaCode.toLowerCase(Locale.ROOT), LocalDateTime.now().plusSeconds(CAPTCHA_EXPIRE_SECONDS)));
        String svg = buildCaptchaSvg(captchaCode);
        String image = "data:image/svg+xml;base64," + Base64.getEncoder()
            .encodeToString(svg.getBytes(StandardCharsets.UTF_8));
        return new AdminCaptchaDTO(captchaId, image, CAPTCHA_EXPIRE_SECONDS);
    }

    @Override
    public AdminLoginResponseDTO login(AdminLoginRequestDTO request) {
        verifyCaptcha(request.captchaId(), request.captchaCode(), request.username());

        SysAdminEntity admin = adminAuthMapper.findByUsername(request.username());
        if (admin == null) {
            adminAuthMapper.addLoginLog(null, request.username(), false, "账号不存在");
            throw new BizException(400, "账号或密码错误");
        }
        if (!request.password().equals(admin.password())) {
            adminAuthMapper.addLoginLog(admin.id(), request.username(), false, "密码错误");
            throw new BizException(400, "账号或密码错误");
        }
        if (admin.status() == null || admin.status() != 1) {
            adminAuthMapper.addLoginLog(admin.id(), request.username(), false, "账号已禁用");
            throw new BizException(400, "账号已禁用");
        }

        LocalDateTime now = LocalDateTime.now();
        adminAuthMapper.updateAdminLoginInfo(admin.id(), now);

        List<String> roleCodes = adminAuthMapper.roleCodesByAdminId(admin.id());
        boolean superAdmin = roleCodes.contains("SUPER_ADMIN");
        Long schoolId = superAdmin ? null : admin.schoolId();
        if (!superAdmin && schoolId == null) {
            schoolId = adminAuthMapper.firstSchoolId();
        }

        AdminSession session = new AdminSession(
            admin.id(),
            admin.username(),
            admin.nickname(),
            roleCodes,
            superAdmin,
            schoolId
        );
        String token = adminTokenService.createToken(session);
        adminAuthMapper.addLoginLog(admin.id(), request.username(), true, null);

        return new AdminLoginResponseDTO(token, toMe(admin, roleCodes, superAdmin, schoolId));
    }

    @Override
    public AdminMeDTO me(AdminSession session) {
        SysAdminEntity admin = adminAuthMapper.findById(session.adminId());
        return toMe(admin, session.roleCodes(), session.superAdmin(), session.schoolId());
    }

    @Override
    public void logout(String token) {
        if (token != null && !token.isBlank()) {
            adminTokenService.remove(token);
        }
    }

    @Override
    public void updatePassword(AdminSession session, AdminUpdatePasswordDTO request, String requestUri) {
        SysAdminEntity admin = adminAuthMapper.findById(session.adminId());
        if (!String.valueOf(admin.password()).equals(request.oldPassword())) {
            throw new BizException("原密码错误");
        }
        adminAuthMapper.updateAdminPassword(session.adminId(), request.newPassword());
        adminAuthMapper.addOperLog(session.adminId(), "登录与权限", "UPDATE_PASSWORD", requestUri, Map.of("username", session.username()));
    }

    private AdminMeDTO toMe(SysAdminEntity admin, List<String> roleCodes, boolean superAdmin, Long schoolId) {
        Map<String, Object> school = adminAuthMapper.schoolById(schoolId);
        return new AdminMeDTO(
            admin.id(),
            admin.username(),
            admin.nickname(),
            admin.phone(),
            admin.email(),
            roleCodes,
            adminAuthMapper.menuListByAdminId(admin.id()),
            superAdmin,
            schoolId,
            school == null ? null : String.valueOf(school.get("schoolName"))
        );
    }

    private void verifyCaptcha(String captchaId, String captchaCode, String username) {
        cleanupExpiredCaptcha();
        if (captchaId == null || captchaId.isBlank() || captchaCode == null || captchaCode.isBlank()) {
            adminAuthMapper.addLoginLog(null, username, false, "验证码缺失");
            throw new BizException(400, "验证码不能为空");
        }
        CaptchaEntry entry = captchaCache.remove(captchaId);
        if (entry == null || entry.expireAt().isBefore(LocalDateTime.now())) {
            adminAuthMapper.addLoginLog(null, username, false, "验证码过期");
            throw new BizException(400, "验证码已过期，请刷新后重试");
        }
        if (!entry.code().equals(captchaCode.trim().toLowerCase(Locale.ROOT))) {
            adminAuthMapper.addLoginLog(null, username, false, "验证码错误");
            throw new BizException(400, "验证码错误");
        }
    }

    private void cleanupExpiredCaptcha() {
        LocalDateTime now = LocalDateTime.now();
        captchaCache.entrySet().removeIf(item -> item.getValue().expireAt().isBefore(now));
    }

    private String randomCaptchaCode(int length) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        StringBuilder builder = new StringBuilder(length);
        for (int index = 0; index < length; index++) {
            builder.append(CAPTCHA_CHARS.charAt(random.nextInt(CAPTCHA_CHARS.length())));
        }
        return builder.toString();
    }

    private String buildCaptchaSvg(String captchaCode) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        StringBuilder noise = new StringBuilder();
        for (int i = 0; i < 6; i++) {
            noise.append("<line x1='").append(random.nextInt(120))
                .append("' y1='").append(random.nextInt(40))
                .append("' x2='").append(random.nextInt(120))
                .append("' y2='").append(random.nextInt(40))
                .append("' stroke='").append(randomColor(140, 220))
                .append("' stroke-width='1' />");
        }
        for (int i = 0; i < 20; i++) {
            noise.append("<circle cx='").append(random.nextInt(120))
                .append("' cy='").append(random.nextInt(40))
                .append("' r='1' fill='").append(randomColor(120, 220))
                .append("' />");
        }
        return "<svg xmlns='http://www.w3.org/2000/svg' width='120' height='40' viewBox='0 0 120 40'>"
            + "<rect width='120' height='40' fill='#f6f8fb'/>"
            + noise
            + "<text x='60' y='27' text-anchor='middle' font-family='Arial, sans-serif' font-size='24' letter-spacing='4' fill='#263238' font-weight='600'>"
            + captchaCode
            + "</text></svg>";
    }

    private String randomColor(int min, int max) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int red = random.nextInt(min, max);
        int green = random.nextInt(min, max);
        int blue = random.nextInt(min, max);
        return String.format("#%02X%02X%02X", red, green, blue);
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Accessors(fluent = true)
    private static class CaptchaEntry {

        private String code;
        private LocalDateTime expireAt;
    }
}
