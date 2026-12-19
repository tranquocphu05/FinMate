package com.finmate.FinMate.repository;

import com.finmate.FinMate.entity.AppUser;
import com.finmate.FinMate.entity.Budget;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BudgetRepository extends JpaRepository<Budget, Long> {
    List<Budget> findByUser(AppUser user);
    Optional<Budget> findByUserAndCategory(AppUser user, String category);
}
