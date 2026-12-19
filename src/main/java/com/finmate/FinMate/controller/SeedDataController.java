package com.finmate.FinMate.controller;

import com.finmate.FinMate.entity.AppUser;
import com.finmate.FinMate.entity.FinancialAccount;
import com.finmate.FinMate.entity.TransactionRecord;
import com.finmate.FinMate.repository.AppUserRepository;
import com.finmate.FinMate.repository.FinancialAccountRepository;
import com.finmate.FinMate.repository.TransactionRecordRepository;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class SeedDataController {

    private final AppUserRepository userRepo;
    private final FinancialAccountRepository accountRepo;
    private final TransactionRecordRepository txRepo;

    public SeedDataController(AppUserRepository userRepo,
                             FinancialAccountRepository accountRepo,
                             TransactionRecordRepository txRepo) {
        this.userRepo = userRepo;
        this.accountRepo = accountRepo;
        this.txRepo = txRepo;
    }

    @GetMapping("/seed-data")
    public Map<String, Object> seedData(@AuthenticationPrincipal OAuth2User principal) {
        Map<String, Object> result = new LinkedHashMap<>();
        
        try {
            if (principal == null) {
                result.put("error", "User not authenticated");
                return result;
            }

            // Get current user
            String zaloId = String.valueOf(principal.getAttribute("id"));
            AppUser user = userRepo.findByZaloId(zaloId).orElse(null);
            
            if (user == null) {
                result.put("error", "User not found");
                return result;
            }

            // Check existing accounts
            var accounts = accountRepo.findByUser(user);
            
            if (accounts.isEmpty()) {
                // Create default account with 10M balance
                FinancialAccount account = new FinancialAccount(user, "Ví chính", 10000000L);
                accountRepo.save(account);
                result.put("created_account", "Ví chính với 10,000,000 ₫");
                accounts = accountRepo.findByUser(user);
            } else if (accounts.stream().allMatch(a -> a.getBalance() == 0)) {
                // Update first account to have 10M balance
                FinancialAccount account = accounts.get(0);
                account.setBalance(10000000L);
                accountRepo.save(account);
                result.put("updated_account", account.getName() + " → 10,000,000 ₫");
            }

            // Check existing transactions
            var transactions = txRepo.findByUserOrderByOccurredAtDescIdDesc(user);
            
            if (transactions.isEmpty()) {
                FinancialAccount account = accounts.get(0);
                
                // Add sample income
                TransactionRecord income = new TransactionRecord(
                    user, account, 
                    TransactionRecord.Type.INCOME, 
                    "Lương tháng 12", 
                    "Thu nhập", 
                    15000000L, 
                    LocalDate.now()
                );
                txRepo.save(income);
                
                // Add sample expense
                TransactionRecord expense = new TransactionRecord(
                    user, account,
                    TransactionRecord.Type.EXPENSE,
                    "Mua sắm",
                    "Mua sắm",
                    5000000L,
                    LocalDate.now()
                );
                txRepo.save(expense);
                
                result.put("created_transactions", 2);
            }

            // Get current state
            long totalBalance = accountRepo.findByUser(user).stream()
                .mapToLong(FinancialAccount::getBalance)
                .sum();
            
            result.put("status", "success");
            result.put("user", user.getName());
            result.put("total_accounts", accountRepo.findByUser(user).size());
            result.put("total_transactions", txRepo.findByUserOrderByOccurredAtDescIdDesc(user).size());
            result.put("total_balance", totalBalance);
            result.put("message", "✅ Data seeded successfully! Refresh dashboard to see changes.");

        } catch (Exception e) {
            result.put("error", e.getMessage());
            e.printStackTrace();
        }

        return result;
    }
}
