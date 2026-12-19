package com.finmate.FinMate.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.security.oauth2.core.endpoint.OAuth2ParameterNames;
import org.springframework.security.oauth2.core.endpoint.PkceParameterNames;
import org.springframework.web.util.UriComponentsBuilder;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

public class ZaloOAuth2AuthorizationRequestResolver implements OAuth2AuthorizationRequestResolver {

    private static final String ZALO_REGISTRATION_ID = "zalo";
    private static final String VERIFIER_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
    private static final int VERIFIER_LENGTH = 43;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final DefaultOAuth2AuthorizationRequestResolver defaultResolver;

    public ZaloOAuth2AuthorizationRequestResolver(ClientRegistrationRepository repo) {
        this.defaultResolver = new DefaultOAuth2AuthorizationRequestResolver(repo, "/oauth2/authorization");
    }

    @Override
    public OAuth2AuthorizationRequest resolve(HttpServletRequest request) {
        return customizeForZalo(this.defaultResolver.resolve(request));
    }

    @Override
    public OAuth2AuthorizationRequest resolve(HttpServletRequest request, String clientRegistrationId) {
        return customizeForZalo(this.defaultResolver.resolve(request, clientRegistrationId));
    }

    private OAuth2AuthorizationRequest customizeForZalo(OAuth2AuthorizationRequest req) {
        if (req == null) {
            return null;
        }
        String registrationId = req.getAttribute(OAuth2ParameterNames.REGISTRATION_ID);
        if (!ZALO_REGISTRATION_ID.equals(registrationId)) {
            return req;
        }

        // Zalo OAuth v4 yêu cầu PKCE (code_verifier đúng 43 ký tự alphanumeric) và param app_id thay cho client_id
        String codeVerifier = generateCodeVerifier();
        String codeChallenge = generateCodeChallenge(codeVerifier);

        // Đảm bảo redirect_uri luôn dùng https (Render chạy sau proxy)
        String redirectUri = req.getRedirectUri();
        if (redirectUri != null && redirectUri.startsWith("http://")) {
            redirectUri = "https://" + redirectUri.substring(7);
        }

        System.out.println("🔗 Zalo redirect_uri: " + redirectUri);

        String authorizationRequestUri = UriComponentsBuilder
                .fromUriString(req.getAuthorizationUri())
                .queryParam("app_id", req.getClientId())
                .queryParam(OAuth2ParameterNames.REDIRECT_URI, redirectUri)
                .queryParam(PkceParameterNames.CODE_CHALLENGE, codeChallenge)
                .queryParam(OAuth2ParameterNames.STATE, req.getState())
                .encode(StandardCharsets.UTF_8)
                .build()
                .toUriString();

        System.out.println("✅ Zalo auth URI: " + authorizationRequestUri);

        return OAuth2AuthorizationRequest.from(req)
                .additionalParameters(params -> {
                    params.clear();
                    params.put("app_id", req.getClientId());
                    params.put(PkceParameterNames.CODE_CHALLENGE, codeChallenge);
                })
                .attributes(attrs -> attrs.put(PkceParameterNames.CODE_VERIFIER, codeVerifier))
                .authorizationRequestUri(authorizationRequestUri)
                .build();
    }

    private String generateCodeVerifier() {
        StringBuilder sb = new StringBuilder(VERIFIER_LENGTH);
        for (int i = 0; i < VERIFIER_LENGTH; i++) {
            sb.append(VERIFIER_CHARS.charAt(SECURE_RANDOM.nextInt(VERIFIER_CHARS.length())));
        }
        return sb.toString();
    }

    private String generateCodeChallenge(String codeVerifier) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(codeVerifier.getBytes(StandardCharsets.US_ASCII));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm not available", e);
        }
    }
}
