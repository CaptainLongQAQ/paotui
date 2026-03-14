package com.yule.admin.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class AdminTokenService {

    private static final String ADMIN_TOKEN_KEY_PREFIX = "auth:admin:token:";
    private static final String ADMIN_USER_TOKEN_KEY_PREFIX = "auth:admin:user:";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final Duration sessionTtl;

    public AdminTokenService(StringRedisTemplate redisTemplate,
                             ObjectMapper objectMapper,
                             @Value("${auth.admin.ttl-seconds:7200}") long ttlSeconds) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.sessionTtl = Duration.ofSeconds(Math.max(ttlSeconds, 60));
    }

    public String createToken(AdminSession session) {
        String token = UUID.randomUUID().toString().replace("-", "");
        String userTokenKey = userTokenKey(session.adminId());
        String oldToken = redisTemplate.opsForValue().get(userTokenKey);

        if (StringUtils.hasText(oldToken) && !oldToken.equals(token)) {
            redisTemplate.delete(tokenKey(oldToken));
        }

        saveSession(token, session);
        redisTemplate.opsForValue().set(userTokenKey, token, sessionTtl);
        return token;
    }

    public AdminSession getSession(String token) {
        if (!StringUtils.hasText(token)) {
            return null;
        }
        String payload = redisTemplate.opsForValue().get(tokenKey(token));
        if (!StringUtils.hasText(payload)) {
            return null;
        }
        try {
            AdminSession session = objectMapper.readValue(payload, AdminSession.class);
            refreshTtl(token, session.adminId());
            return session;
        } catch (Exception exception) {
            redisTemplate.delete(tokenKey(token));
            return null;
        }
    }

    public void remove(String token) {
        if (!StringUtils.hasText(token)) {
            return;
        }
        String tokenStorageKey = tokenKey(token);
        String payload = redisTemplate.opsForValue().get(tokenStorageKey);
        redisTemplate.delete(tokenStorageKey);

        if (!StringUtils.hasText(payload)) {
            return;
        }
        try {
            AdminSession session = objectMapper.readValue(payload, AdminSession.class);
            String userTokenKey = userTokenKey(session.adminId());
            String currentToken = redisTemplate.opsForValue().get(userTokenKey);
            if (token.equals(currentToken)) {
                redisTemplate.delete(userTokenKey);
            }
        } catch (Exception ignored) {
        }
    }

    private void saveSession(String token, AdminSession session) {
        try {
            String payload = objectMapper.writeValueAsString(session);
            redisTemplate.opsForValue().set(tokenKey(token), payload, sessionTtl);
        } catch (Exception exception) {
            throw new IllegalStateException("保存管理员会话失败", exception);
        }
    }

    private void refreshTtl(String token, Long adminId) {
        redisTemplate.expire(tokenKey(token), sessionTtl);
        if (adminId != null) {
            redisTemplate.expire(userTokenKey(adminId), sessionTtl);
        }
    }

    private String tokenKey(String token) {
        return ADMIN_TOKEN_KEY_PREFIX + token;
    }

    private String userTokenKey(Long adminId) {
        return ADMIN_USER_TOKEN_KEY_PREFIX + adminId;
    }
}
