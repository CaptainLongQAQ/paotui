package com.yule.admin.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class AppTokenService {

    private static final String APP_TOKEN_KEY_PREFIX = "auth:app:token:";
    private static final String APP_USER_TOKEN_KEY_PREFIX = "auth:app:user:";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final Duration sessionTtl;

    public AppTokenService(StringRedisTemplate redisTemplate,
                           ObjectMapper objectMapper,
                           @Value("${auth.app.ttl-seconds:2592000}") long ttlSeconds) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.sessionTtl = Duration.ofSeconds(Math.max(ttlSeconds, 60));
    }

    public String createToken(AppSession session) {
        String token = UUID.randomUUID().toString().replace("-", "");
        String userTokenKey = userTokenKey(session.userId());
        String oldToken = redisTemplate.opsForValue().get(userTokenKey);
        if (StringUtils.hasText(oldToken) && !oldToken.equals(token)) {
            redisTemplate.delete(tokenKey(oldToken));
        }

        saveSession(token, session);
        redisTemplate.opsForValue().set(userTokenKey, token, sessionTtl);
        return token;
    }

    public AppSession getSession(String token) {
        if (!StringUtils.hasText(token)) {
            return null;
        }
        String payload = redisTemplate.opsForValue().get(tokenKey(token));
        if (!StringUtils.hasText(payload)) {
            return null;
        }
        try {
            AppSession session = objectMapper.readValue(payload, AppSession.class);
            refreshTtl(token, session.userId());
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
            AppSession session = objectMapper.readValue(payload, AppSession.class);
            String userTokenKey = userTokenKey(session.userId());
            String currentToken = redisTemplate.opsForValue().get(userTokenKey);
            if (token.equals(currentToken)) {
                redisTemplate.delete(userTokenKey);
            }
        } catch (Exception ignored) {
        }
    }

    private void saveSession(String token, AppSession session) {
        try {
            String payload = objectMapper.writeValueAsString(session);
            redisTemplate.opsForValue().set(tokenKey(token), payload, sessionTtl);
        } catch (Exception exception) {
            throw new IllegalStateException("保存小程序会话失败", exception);
        }
    }

    private void refreshTtl(String token, Long userId) {
        redisTemplate.expire(tokenKey(token), sessionTtl);
        if (userId != null) {
            redisTemplate.expire(userTokenKey(userId), sessionTtl);
        }
    }

    private String tokenKey(String token) {
        return APP_TOKEN_KEY_PREFIX + token;
    }

    private String userTokenKey(Long userId) {
        return APP_USER_TOKEN_KEY_PREFIX + userId;
    }
}
