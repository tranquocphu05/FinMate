package com.finmate.FinMate.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.security.oauth2.client.endpoint.OAuth2AccessTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.endpoint.OAuth2AccessTokenResponse;
import org.springframework.security.oauth2.core.endpoint.PkceParameterNames;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.Map;

@Component
public class ZaloTokenResponseClient implements OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> {

    @Value("${spring.security.oauth2.client.registration.zalo.client-secret}")
    private String zaloSecret;

    @Override
    @SuppressWarnings("unchecked")
    public OAuth2AccessTokenResponse getTokenResponse(OAuth2AuthorizationCodeGrantRequest grantRequest) {
        String code = grantRequest.getAuthorizationExchange().getAuthorizationResponse().getCode();
        String appId = grantRequest.getClientRegistration().getClientId();
        String codeVerifier = grantRequest.getAuthorizationExchange()
                .getAuthorizationRequest()
                .getAttribute(PkceParameterNames.CODE_VERIFIER);

        System.out.println("🔑 Authorization code=" + code);
        System.out.println("🔑 app_id=" + appId);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        headers.set("secret_key", zaloSecret);

        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("code", code);
        body.add("app_id", appId);
        body.add("grant_type", "authorization_code");
        if (codeVerifier != null && !codeVerifier.isBlank()) {
            body.add(PkceParameterNames.CODE_VERIFIER, codeVerifier);
            System.out.println("📤 Token request body: code, app_id, grant_type, code_verifier (PKCE)");
        } else {
            System.out.println("📤 Token request body: code, app_id, grant_type (no code_verifier)");
        }

        try {
            RestTemplate restTemplate = new RestTemplate();
            restTemplate.getMessageConverters().add(0, new StringHttpMessageConverter(StandardCharsets.UTF_8));

            HttpEntity<MultiValueMap<String, String>> entity = new HttpEntity<>(body, headers);
            ResponseEntity<String> rawResponse = restTemplate.postForEntity(
                    "https://oauth.zaloapp.com/v4/access_token", entity, String.class);

            String rawBody = rawResponse.getBody();
            System.out.println("✅ Zalo raw token response: " + rawBody);

            Map<String, Object> tokenBody = parseJson(rawBody);

            if (tokenBody == null || isZaloError(tokenBody.get("error")) || tokenBody.get("access_token") == null) {
                throw new OAuth2AuthenticationException(
                        new OAuth2Error("zalo_token_error", "Lỗi từ Zalo: " + rawBody, null));
            }

            String accessToken = String.valueOf(tokenBody.get("access_token"));
            long expiresIn = Long.parseLong(String.valueOf(tokenBody.getOrDefault("expires_in", "86400")));

            OAuth2AccessTokenResponse.Builder builder = OAuth2AccessTokenResponse
                    .withToken(accessToken)
                    .tokenType(OAuth2AccessToken.TokenType.BEARER)
                    .expiresIn(expiresIn);

            if (tokenBody.get("refresh_token") != null) {
                builder.refreshToken(String.valueOf(tokenBody.get("refresh_token")));
            }

            return builder.build();

        } catch (OAuth2AuthenticationException e) {
            throw e;
        } catch (Exception e) {
            System.err.println("❌ Zalo token exchange error: " + e.getMessage());
            throw new OAuth2AuthenticationException(
                    new OAuth2Error("zalo_token_error", e.getMessage(), null));
        }
    }

    private boolean isZaloError(Object errorVal) {
        if (errorVal == null) {
            return false;
        }
        if (errorVal instanceof Number) {
            return ((Number) errorVal).intValue() != 0;
        }
        return !"0".equals(String.valueOf(errorVal));
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> parseJson(String json) {
        try {
            org.springframework.boot.json.BasicJsonParser parser = new org.springframework.boot.json.BasicJsonParser();
            return parser.parseMap(json);
        } catch (Exception e) {
            System.err.println("❌ JSON parse error: " + e.getMessage());
            return null;
        }
    }
}
