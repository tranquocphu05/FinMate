package com.finmate.FinMate.repository;

import com.finmate.FinMate.entity.AppUser;
import com.finmate.FinMate.entity.FinancialAccount;
import com.finmate.FinMate.entity.TransactionRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface TransactionRecordRepository extends JpaRepository<TransactionRecord, Long> {
    List<TransactionRecord> findByUserOrderByOccurredAtDescIdDesc(AppUser user);
    List<TransactionRecord> findByUserAndOccurredAtBetween(AppUser user, LocalDate start, LocalDate end);
    List<TransactionRecord> findTop10ByUserOrderByOccurredAtDescIdDesc(AppUser user);

    @Modifying
    @Query("update TransactionRecord t set t.account = null where t.account = :account")
    void clearAccountReference(@Param("account") FinancialAccount account);
}
