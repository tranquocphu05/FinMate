package com.finmate.FinMate.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "financial_accounts")
public class FinancialAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private long balance = 0L;

    public FinancialAccount() {}

    public FinancialAccount(AppUser user, String name, long balance) {
        this.user = user;
        this.name = name;
        this.balance = balance;
    }

    public Long getId() { return id; }
    public AppUser getUser() { return user; }
    public void setUser(AppUser user) { this.user = user; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public long getBalance() { return balance; }
    public void setBalance(long balance) { this.balance = balance; }
}
