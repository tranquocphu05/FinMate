package com.finmate.FinMate.controller;

import com.finmate.FinMate.entity.AppUser;
import com.finmate.FinMate.entity.FinancialAccount;
import com.finmate.FinMate.service.DashboardService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardApiController {

    private final DashboardService dashboardService;

    public DashboardApiController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> getDashboard(
            @AuthenticationPrincipal OAuth2User principal,
            @RequestParam(name = "period", defaultValue = "month") String period,
            @RequestParam(name = "month", required = false) String month,
            @RequestParam(name = "scope", defaultValue = "personal") String scope) {
        try {
            if (principal == null) {
                System.err.println("❌ Principal is null - user not authenticated");
                return ResponseEntity.status(401).build();
            }
            
            System.out.println("🔍 Getting dashboard for user: " + principal.getAttribute("name"));
            AppUser user = dashboardService.getOrCreateUser(principal);
            System.out.println("✅ User loaded: " + user.getName() + " (ID: " + user.getId() + ")");
            
            Map<String, Object> data = dashboardService.getDashboardData(user, period, month);
            // Thêm scope vào response để frontend đồng bộ
            data.put("scope", scope);
            System.out.println("✅ Dashboard data loaded successfully");
            System.out.println("  - Total Balance: " + data.get("totalBalance"));
            System.out.println("  - Accounts: " + ((java.util.List<?>) data.get("accounts")).size());
            
            return ResponseEntity.ok(data);
        } catch (Throwable e) {
            System.err.println("❌ Error in getDashboard:");
            e.printStackTrace();
            String msg = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            return ResponseEntity.status(500).body(Map.of(
                "error", "Internal server error (" + e.getClass().getSimpleName() + "): " + msg,
                "type", e.getClass().getSimpleName()
            ));
        }
    }

    @PostMapping("/transactions")
    public ResponseEntity<?> addTransaction(
            @AuthenticationPrincipal OAuth2User principal,
            @RequestBody Map<String, Object> body) {
        if (principal == null) return ResponseEntity.status(401).build();
        AppUser user = dashboardService.getOrCreateUser(principal);
        try {
            TransactionPayload payload = parseTransactionPayload(body);
            dashboardService.addTransaction(user, payload.type, payload.title, payload.category, payload.amount, payload.occurredAt, payload.accountId);
            return ResponseEntity.ok(Map.of("status", "ok"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/transactions/{id}")
    public ResponseEntity<?> updateTransaction(
            @AuthenticationPrincipal OAuth2User principal,
            @PathVariable("id") Long id,
            @RequestBody Map<String, Object> body) {
        if (principal == null) return ResponseEntity.status(401).build();
        AppUser user = dashboardService.getOrCreateUser(principal);
        try {
            TransactionPayload payload = parseTransactionPayload(body);
            dashboardService.updateTransaction(user, id, payload.type, payload.title, payload.category, payload.amount, payload.occurredAt, payload.accountId);
            return ResponseEntity.ok(Map.of("status", "ok"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @DeleteMapping("/transactions/{id}")
    public ResponseEntity<?> deleteTransaction(
            @AuthenticationPrincipal OAuth2User principal,
            @PathVariable("id") Long id) {
        if (principal == null) return ResponseEntity.status(401).build();
        AppUser user = dashboardService.getOrCreateUser(principal);
        try {
            dashboardService.deleteTransaction(user, id);
            return ResponseEntity.ok(Map.of("status", "ok"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    private TransactionPayload parseTransactionPayload(Map<String, Object> body) {
        String type = String.valueOf(body.getOrDefault("type", "EXPENSE"));
        String title = body.get("title") != null ? String.valueOf(body.get("title")).trim() : "";
        String category = body.get("category") != null ? String.valueOf(body.get("category")) : "Khác";
        long amount;
        try {
            amount = Long.parseLong(String.valueOf(body.getOrDefault("amount", "0")));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Số tiền không hợp lệ");
        }
        LocalDate date;
        try {
            String dateStr = body.get("occurredAt") != null ? String.valueOf(body.get("occurredAt")).trim() : "";
            date = dateStr.isBlank() ? LocalDate.now() : LocalDate.parse(dateStr);
        } catch (Exception e) {
            throw new IllegalArgumentException("Ngày giao dịch không hợp lệ");
        }
        Long accountId = null;
        if (body.get("accountId") != null && !String.valueOf(body.get("accountId")).isBlank()) {
            try {
                accountId = Long.parseLong(String.valueOf(body.get("accountId")));
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Tài khoản không hợp lệ");
            }
        }
        if (title.isBlank() || amount <= 0) {
            throw new IllegalArgumentException("Tên giao dịch và số tiền phải hợp lệ");
        }
        return new TransactionPayload(type, title, category, amount, date, accountId);
    }

    private record TransactionPayload(
            String type,
            String title,
            String category,
            long amount,
            LocalDate occurredAt,
            Long accountId
    ) {}

    @PostMapping("/accounts")
    public ResponseEntity<?> saveAccount(
            @AuthenticationPrincipal OAuth2User principal,
            @RequestBody Map<String, Object> body) {
        if (principal == null) return ResponseEntity.status(401).build();
        AppUser user = dashboardService.getOrCreateUser(principal);

        try {
            System.out.println("📥 Received account save request: " + body);

            Object rawId = body.get("id");
            Long id = null;
            if (rawId != null) {
                String idStr = String.valueOf(rawId).trim();
                if (!idStr.isBlank() && !"null".equalsIgnoreCase(idStr)) {
                    id = Long.parseLong(idStr);
                }
            }

            Object rawName = body.get("name");
            String name = rawName != null ? String.valueOf(rawName).trim() : "";
            if (name.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Tên tài khoản không được để trống"));
            }

            long balance;
            try {
                Object rawBalance = body.get("balance");
                if (rawBalance == null || String.valueOf(rawBalance).isBlank()) {
                    balance = 0L;
                } else {
                    balance = new java.math.BigDecimal(String.valueOf(rawBalance).trim()).longValueExact();
                }
            } catch (NumberFormatException | ArithmeticException e) {
                return ResponseEntity.badRequest().body(Map.of("error", "Số dư không hợp lệ"));
            }

            System.out.println("💾 Calling upsertAccount...");
            FinancialAccount savedAccount = dashboardService.upsertAccount(user, id, name, balance);
            System.out.println("✅ Account saved successfully - Returned ID: " + savedAccount.getId() + ", Balance: " + savedAccount.getBalance());

            return ResponseEntity.ok(Map.of(
                "status", "ok",
                "account", Map.of(
                    "id", savedAccount.getId(),
                    "name", savedAccount.getName(),
                    "balance", savedAccount.getBalance()
                )
            ));
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body(Map.of("error", "ID tài khoản không hợp lệ"));
        } catch (IllegalArgumentException e) {
            System.err.println("❌ Save account error: " + e.getMessage());
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            System.err.println("❌ Unexpected error saving account: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(500).body(Map.of("error", "Lỗi server: " + e.getMessage()));
        }
    }

    @DeleteMapping("/accounts/{id}")
    public ResponseEntity<?> deleteAccount(
            @AuthenticationPrincipal OAuth2User principal,
            @PathVariable("id") Long id) {
        if (principal == null) return ResponseEntity.status(401).build();
        AppUser user = dashboardService.getOrCreateUser(principal);
        try {
            dashboardService.deleteAccount(user, id);
            return ResponseEntity.ok(Map.of("status", "ok"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/budgets")
    public ResponseEntity<?> saveBudget(
            @AuthenticationPrincipal OAuth2User principal,
            @RequestBody Map<String, Object> body) {
        if (principal == null) return ResponseEntity.status(401).build();
        AppUser user = dashboardService.getOrCreateUser(principal);
        try {
            String category = body.get("category") != null ? String.valueOf(body.get("category")).trim() : "";
            long limitAmount = Long.parseLong(String.valueOf(body.getOrDefault("limitAmount", "0")));
            if (category.isBlank() || limitAmount <= 0) {
                return ResponseEntity.badRequest().body(Map.of("error", "Danh mục và hạn mức phải lớn hơn 0"));
            }
            dashboardService.upsertBudget(user, category, limitAmount);
            return ResponseEntity.ok(Map.of("status", "ok"));
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body(Map.of("error", "Hạn mức không hợp lệ"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/budgets/{id}")
    public ResponseEntity<?> updateBudget(
            @AuthenticationPrincipal OAuth2User principal,
            @PathVariable("id") Long id,
            @RequestBody Map<String, Object> body) {
        if (principal == null) return ResponseEntity.status(401).build();
        AppUser user = dashboardService.getOrCreateUser(principal);
        try {
            String category = body.get("category") != null ? String.valueOf(body.get("category")).trim() : "";
            long limitAmount = Long.parseLong(String.valueOf(body.getOrDefault("limitAmount", "0")));
            if (category.isBlank() || limitAmount <= 0) {
                return ResponseEntity.badRequest().body(Map.of("error", "Danh mục và hạn mức phải lớn hơn 0"));
            }
            dashboardService.updateBudget(user, id, category, limitAmount);
            return ResponseEntity.ok(Map.of("status", "ok"));
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body(Map.of("error", "Hạn mức không hợp lệ"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @DeleteMapping("/budgets/{id}")
    public ResponseEntity<?> deleteBudget(
            @AuthenticationPrincipal OAuth2User principal,
            @PathVariable("id") Long id) {
        if (principal == null) return ResponseEntity.status(401).build();
        AppUser user = dashboardService.getOrCreateUser(principal);
        try {
            dashboardService.deleteBudget(user, id);
            return ResponseEntity.ok(Map.of("status", "ok"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}
