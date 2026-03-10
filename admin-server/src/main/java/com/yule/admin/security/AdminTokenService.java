package com.yule.admin.security;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class AdminTokenService {

    private final Map<String, AdminSession> tokenStore = new ConcurrentHashMap<>();

    public String createToken(AdminSession session) {
        String token = UUID.randomUUID().toString().replace("-", "");
        tokenStore.put(token, session);
        return token;
    }

    public AdminSession getSession(String token) {
        return tokenStore.get(token);
    }

    public void remove(String token) {
        tokenStore.remove(token);
    }
}
