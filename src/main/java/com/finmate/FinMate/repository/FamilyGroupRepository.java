package com.finmate.FinMate.repository;

import com.finmate.FinMate.entity.AppUser;
import com.finmate.FinMate.entity.FamilyGroup;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FamilyGroupRepository extends JpaRepository<FamilyGroup, Long> {
    Optional<FamilyGroup> findFirstByOwnerOrderByIdAsc(AppUser owner);
    Optional<FamilyGroup> findByInviteCodeIgnoreCase(String inviteCode);
}
