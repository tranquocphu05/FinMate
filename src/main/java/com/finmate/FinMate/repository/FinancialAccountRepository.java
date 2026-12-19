package com.finmate.FinMate.repository;

import com.finmate.FinMate.entity.AppUser;
import com.finmate.FinMate.entity.FinancialAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FinancialAccountRepository extends JpaRepository<FinancialAccount, Long> {
    List<FinancialAccount> findByUser(AppUser user);
    List<FinancialAccount> findByUserOrderByIdAsc(AppUser user);
}
