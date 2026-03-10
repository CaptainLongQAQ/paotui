package com.yule.admin.security;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class AppTokenService {

    private final Map<String, AppSession> tokenStore = new ConcurrentHashMap<>();

    public String createToken(AppSession session) {
        String token = UUID.randomUUID().toString().replace("-", "");
        tokenStore.put(token, session);
        return token;
    }

    public AppSession getSession(String token) {
        return tokenStore.get(token);
    }

    public void remove(String token) {
        tokenStore.remove(token);
    }
}