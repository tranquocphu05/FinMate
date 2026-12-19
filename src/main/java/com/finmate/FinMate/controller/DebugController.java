package com.finmate.FinMate.controller;

import com.finmate.FinMate.entity.AppUser;
import com.finmate.FinMate.repository.AppUserRepository;
import com.finmate.FinMate.repository.FinancialAccountRepository;
import com.finmate.FinMate.repository.TransactionRecordRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/debug")
public class DebugController {

    private final AppUserRepository userRepo;
    private final FinancialAccountRepository accountRepo;
    private final TransactionRecordRepository txRepo;

    public DebugController(AppUserRepository userRepo, 
                          FinancialAccountRepository accountRepo,
                          TransactionRecordRepository txRepo) {
        this.userRepo = userRepo;
        this.accountRepo = accountRepo;
        this.txRepo = txRepo;
    }

    @GetMapping("/database-stats")
    public Map<String, Object> getDatabaseStats() {
        Map<String, Object> stats = new LinkedHashMap<>();
        
        long userCount = userRepo.count();
        long accountCount = accountRepo.count();
        long txCount = txRepo.count();
        
        stats.put("database", "FinMate");
        stats.put("users", userCount);
        stats.put("accounts", accountCount);
        stats.put("transactions", txCount);
        
        // Get total balance
        long totalBalance = accountRepo.findAll().stream()
                .mapToLong(a -> a.getBalance())
                .sum();
        stats.put("totalBalance", totalBalance);
        
        // Get user details
        if (userCount > 0) {
            AppUser firstUser = userRepo.findAll().get(0);
            stats.put("firstUser", Map.of(
                "id", firstUser.getId(),
                "zaloId", firstUser.getZaloId(),
                "name", firstUser.getName()
            ));
            
            // Get accounts for first user
            long userAccounts = accountRepo.findByUser(firstUser).size();
            long userTxs = txRepo.findByUserOrderByOccurredAtDescIdDesc(firstUser).size();
            stats.put("firstUserAccounts", userAccounts);
            stats.put("firstUserTransactions", userTxs);
        }
        
        return stats;
    }
}
