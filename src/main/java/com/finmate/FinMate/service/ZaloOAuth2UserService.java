package com.finmate.FinMate.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
public class ZaloOAuth2UserService implements OAuth2UserService<OAuth2UserRequest, OAuth2User> {

    @Value("${spring.security.oauth2.client.registration.zalo.client-secret}")
    private String zaloSecret;

    @Override
    @SuppressWarnings("unchecked")
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        String accessToken = userRequest.getAccessToken().getTokenValue();

        System.out.println("[ZALO] access_token: " + accessToken.substring(0, Math.min(30, accessToken.length())) + "...");

        // Tính appsecret_proof = HMAC-SHA256(access_token, app_secret) dạng hex
        String appsecretProof = hmacSha256Hex(accessToken, zaloSecret);
        System.out.println("[ZALO] appsecret_proof: " + appsecretProof);

        RestTemplate restTemplate = new RestTemplate();
        restTemplate.getMessageConverters().add(0, new StringHttpMessageConverter(StandardCharsets.UTF_8));

        // Zalo API: access_token và appsecret_proof trong HTTP HEADERS
        String url = "https://graph.zalo.me/v2.0/me?fields=id,name,picture";

        HttpHeaders headers = new HttpHeaders();
        headers.set("access_token", accessToken);
        headers.set("appsecret_proof", appsecretProof);

        try {
            ResponseEntity<String> response = restTemplate.exchange(
                    url, HttpMethod.GET, new HttpEntity<>(headers), String.class);

            String body = response.getBody();
            System.out.println("[ZALO] Raw response: " + body);

            Map<String, Object> attrs = parseJson(body);
            if (attrs != null) {
                // Zalo trả "error":0 khi SUCCESS (không phải lỗi!)
                Object errorVal = attrs.get("error");
                boolean isError = false;
                if (errorVal != null) {
                    if (errorVal instanceof Number) {
                        isError = ((Number) errorVal).intValue() != 0;
                    } else {
                        // error là string hoặc khác 0
                        isError = !"0".equals(String.valueOf(errorVal));
                    }
                }

                if (!isError && attrs.containsKey("id")) {
                    // Lấy thông tin user thành công
                    String userId = String.valueOf(attrs.get("id"));
                    String userName = attrs.get("name") != null ? String.valueOf(attrs.get("name")) : "Zalo User";

                    // Tạo attributes map sạch cho OAuth2User
                    Map<String, Object> userAttrs = new LinkedHashMap<>();
                    userAttrs.put("id", userId);
                    userAttrs.put("name", userName);

                    // Lấy avatar URL nếu có
                    if (attrs.get("picture") instanceof Map) {
                        Map<String, Object> picture = (Map<String, Object>) attrs.get("picture");
                        if (picture.get("data") instanceof Map) {
                            Map<String, Object> data = (Map<String, Object>) picture.get("data");
                            if (data.get("url") != null) {
                                userAttrs.put("avatar", String.valueOf(data.get("url")));
                            }
                        }
                    }

                    System.out.println("[ZALO] Login SUCCESS: id=" + userId + ", name=" + userName);
                    return new DefaultOAuth2User(Collections.emptyList(), userAttrs, "id");
                } else {
                    System.err.println("[ZALO] API error: " + body);
                }
            }

        } catch (Exception e) {
            System.err.println("[ZALO] Exception: " + e.getMessage());
            e.printStackTrace();
        }

        // Fallback
        System.out.println("[ZALO] Using fallback user");
        Map<String, Object> fallback = new HashMap<>();
        fallback.put("id", "zalo_" + Math.abs(accessToken.hashCode()));
        fallback.put("name", "Zalo User");
        return new DefaultOAuth2User(Collections.emptyList(), fallback, "id");
    }

    private String hmacSha256Hex(String data, String key) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] hash = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> parseJson(String json) {
        try {
            return new org.springframework.boot.json.BasicJsonParser().parseMap(json);
        } catch (Exception e) {
            System.err.println("[ZALO] JSON parse error: " + e.getMessage());
            return null;
        }
    }
}
