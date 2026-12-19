package com.finmate.FinMate.controller;

import com.finmate.FinMate.entity.AppUser;
import com.finmate.FinMate.service.DashboardService;
import com.finmate.FinMate.service.FamilyService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/family")
public class FamilyApiController {

    private final DashboardService dashboardService;
    private final FamilyService familyService;

    public FamilyApiController(DashboardService dashboardService, FamilyService familyService) {
        this.dashboardService = dashboardService;
        this.familyService = familyService;
    }

    @GetMapping
    public ResponseEntity<?> getFamily(@AuthenticationPrincipal OAuth2User principal) {
        if (principal == null) return ResponseEntity.status(401).build();
        AppUser user = dashboardService.getOrCreateUser(principal);
        return ResponseEntity.ok(familyService.getFamilyData(user));
    }

    @PostMapping("/create")
    public ResponseEntity<?> createFamily(
            @AuthenticationPrincipal OAuth2User principal,
            @RequestBody(required = false) Map<String, Object> body) {
        if (principal == null) return ResponseEntity.status(401).build();
        AppUser user = dashboardService.getOrCreateUser(principal);
        String name = body != null && body.get("name") != null ? String.valueOf(body.get("name")) : null;
        return ResponseEntity.ok(familyService.createFamily(user, name));
    }

    @PostMapping("/join")
    public ResponseEntity<?> joinFamily(
            @AuthenticationPrincipal OAuth2User principal,
            @RequestBody Map<String, Object> body) {
        if (principal == null) return ResponseEntity.status(401).build();
        AppUser user = dashboardService.getOrCreateUser(principal);
        try {
            String phone = body.get("phone") != null ? String.valueOf(body.get("phone")) : null;
            String inviteCode = body.get("inviteCode") != null ? String.valueOf(body.get("inviteCode")) : null;
            return ResponseEntity.ok(familyService.joinFamily(user, phone, inviteCode));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/members")
    public ResponseEntity<?> saveMember(
            @AuthenticationPrincipal OAuth2User principal,
            @RequestBody Map<String, Object> body) {
        if (principal == null) return ResponseEntity.status(401).build();
        AppUser user = dashboardService.getOrCreateUser(principal);
        try {
            Long id = null;
            if (body.get("id") != null && !String.valueOf(body.get("id")).isBlank()
                    && !"null".equalsIgnoreCase(String.valueOf(body.get("id")))) {
                id = Long.parseLong(String.valueOf(body.get("id")));
            }
            String phone = body.get("phone") != null ? String.valueOf(body.get("phone")) : null;
            String targetZaloId = body.get("targetZaloId") != null ? String.valueOf(body.get("targetZaloId")) : null;
            String name = body.get("name") != null ? String.valueOf(body.get("name")) : "";
            String relation = body.get("relation") != null ? String.valueOf(body.get("relation")) : "Thành viên";
            String role = body.get("role") != null ? String.valueOf(body.get("role")) : "Thành viên";
            long monthlyContribution = 0L;
            if (body.get("monthlyContribution") != null && !String.valueOf(body.get("monthlyContribution")).isBlank()) {
                monthlyContribution = new java.math.BigDecimal(String.valueOf(body.get("monthlyContribution")).trim()).longValue();
            }
            return ResponseEntity.ok(familyService.upsertMember(user, id, phone, targetZaloId, name, relation, role, monthlyContribution));
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body(Map.of("error", "Dữ liệu số không hợp lệ"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @DeleteMapping("/members/{id}")
    public ResponseEntity<?> deleteMember(
            @AuthenticationPrincipal OAuth2User principal,
            @PathVariable("id") Long id) {
        if (principal == null) return ResponseEntity.status(401).build();
        AppUser user = dashboardService.getOrCreateUser(principal);
        try {
            return ResponseEntity.ok(familyService.deleteMember(user, id));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}
