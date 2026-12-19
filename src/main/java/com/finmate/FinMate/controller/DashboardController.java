package com.finmate.FinMate.controller;

import com.finmate.FinMate.entity.AppUser;
import com.finmate.FinMate.service.DashboardService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Map;

@Controller
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal OAuth2User principal, Model model) {
        if (principal != null) {
            AppUser user = dashboardService.getOrCreateUser(principal);
            
            // Lấy dữ liệu dashboard (số dư, giao dịch, biểu đồ, v.v.)
            Map<String, Object> dashboardData = dashboardService.getDashboardData(user, "month", null);
            
            // Thêm user info vào model
            model.addAttribute("name", user.getName());
            model.addAttribute("avatar", user.getAvatar());
            model.addAttribute("zaloId", user.getZaloId());
            
            // Thêm tất cả dashboard data vào model
            model.addAllAttributes(dashboardData);
            
            System.out.println("📊 Dashboard data loaded:");
            System.out.println("  - Total Balance: " + dashboardData.get("totalBalance"));
            System.out.println("  - Total Income: " + dashboardData.get("totalIncome"));
            System.out.println("  - Total Expense: " + dashboardData.get("totalExpense"));
            System.out.println("  - Accounts: " + ((java.util.List<?>) dashboardData.get("accounts")).size());
            System.out.println("  - Transactions: " + ((java.util.List<?>) dashboardData.get("transactions")).size());
        }
        return "dashboard";
    }
}
