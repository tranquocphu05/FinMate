package com.finmate.FinMate.repository;

import com.finmate.FinMate.entity.AppUser;
import com.finmate.FinMate.entity.FamilyGroup;
import com.finmate.FinMate.entity.FamilyMember;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FamilyMemberRepository extends JpaRepository<FamilyMember, Long> {
    List<FamilyMember> findByFamilyOrderByIdAsc(FamilyGroup family);
    Optional<FamilyMember> findFirstByMemberUserOrderByIdAsc(AppUser memberUser);
    List<FamilyMember> findByTargetZaloIdAndMemberUserIsNull(String targetZaloId);
    List<FamilyMember> findByPhoneAndMemberUserIsNullOrderByIdDesc(String phone);
    Optional<FamilyMember> findFirstByFamilyAndPhone(FamilyGroup family, String phone);
    boolean existsByMemberUserIsNull();
}
