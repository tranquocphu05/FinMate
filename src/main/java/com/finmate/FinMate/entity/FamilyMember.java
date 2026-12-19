package com.finmate.FinMate.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "family_members")
public class FamilyMember {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "family_id", nullable = false)
    private FamilyGroup family;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_user_id")
    private AppUser memberUser;

    @Column(length = 20)
    private String phone;

    @Column(name = "target_zalo_id", length = 64)
    private String targetZaloId;

    @Column(name = "display_name", nullable = false)
    private String displayName;

    @Column(nullable = false)
    private String relation = "Thành viên";

    @Column(nullable = false, length = 32)
    private String role = "Thành viên";

    @Column(name = "monthly_contribution", nullable = false)
    private long monthlyContribution = 0L;

    @Column(nullable = false, length = 20)
    private String status = "PENDING";

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public FamilyMember() {}

    public Long getId() { return id; }
    public FamilyGroup getFamily() { return family; }
    public void setFamily(FamilyGroup family) { this.family = family; }
    public AppUser getMemberUser() { return memberUser; }
    public void setMemberUser(AppUser memberUser) { this.memberUser = memberUser; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getTargetZaloId() { return targetZaloId; }
    public void setTargetZaloId(String targetZaloId) { this.targetZaloId = targetZaloId; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public String getRelation() { return relation; }
    public void setRelation(String relation) { this.relation = relation; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public long getMonthlyContribution() { return monthlyContribution; }
    public void setMonthlyContribution(long monthlyContribution) { this.monthlyContribution = monthlyContribution; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
