package com.yule.admin.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yule.admin.common.BizException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class WeChatMiniAuthService {

    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final ObjectMapper objectMapper;

    @Value("${wechat.mini.appid:}")
    private String appId;

    @Value("${wechat.mini.secret:}")
    private String appSecret;

    public WeChatMiniAuthService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public WechatSession code2Session(String code) {
        if (code == null || code.isBlank()) {
            throw new BizException("缺少微信登录凭证 code");
        }
        if (appId == null || appId.isBlank() || appSecret == null || appSecret.isBlank()) {
            throw new BizException("后端未配置微信小程序 appid 或 secret，无法完成真实微信登录");
        }
        try {
            String api = "https://api.weixin.qq.com/sns/jscode2session?appid="
                + URLEncoder.encode(appId, StandardCharsets.UTF_8)
                + "&secret="
                + URLEncoder.encode(appSecret, StandardCharsets.UTF_8)
                + "&js_code="
                + URLEncoder.encode(code, StandardCharsets.UTF_8)
                + "&grant_type=authorization_code";
            HttpRequest request = HttpRequest.newBuilder(URI.create(api)).GET().build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            JsonNode root = objectMapper.readTree(response.body());
            int errCode = root.path("errcode").asInt(0);
            if (errCode != 0) {
                String errMsg = root.path("errmsg").asText("unknown error");
                throw new BizException("微信登录失败：" + errMsg + "（" + errCode + "）");
            }
            String openId = root.path("openid").asText("");
            if (openId.isBlank()) {
                throw new BizException("微信登录失败：未获取到 openid");
            }
            return new WechatSession(
                openId,
                root.path("unionid").asText(null),
                root.path("session_key").asText(null)
            );
        } catch (BizException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new BizException("请求微信 code2Session 失败：" + exception.getMessage());
        }
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Accessors(fluent = true)
    public static class WechatSession {

        private String openId;
        private String unionId;
        private String sessionKey;
    }
}
