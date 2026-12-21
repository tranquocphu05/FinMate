package com.finmate.FinMate.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "app_users")
public class AppUser {

    public enum AuthProvider { LOCAL, ZALO }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Zalo login
    @Column(name = "zalo_id", unique = true)
    private String zaloId;

    // Email/password login
    @Column(unique = true)
    private String email;

    @Column
    private String password;

    @Column(name = "email_verified", nullable = false)
    private boolean emailVerified = false;

    @Column(name = "verification_token")
    private String verificationToken;

    @Column(name = "verification_token_expiry")
    private LocalDateTime verificationTokenExpiry;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AuthProvider provider = AuthProvider.LOCAL;

    @Column(nullable = false)
    private String name;

    @Column(length = 1000)
    private String avatar;

    @Column(length = 20)
    private String phone;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public AppUser() {}

    // Constructor cho Zalo login
    public AppUser(String zaloId, String name, String avatar) {
        this.zaloId = zaloId;
        this.name = name;
        this.avatar = avatar;
        this.provider = AuthProvider.ZALO;
        this.emailVerified = true;
        this.createdAt = LocalDateTime.now();
    }

    // Constructor cho email/password login
    public AppUser(String email, String password, String name, AuthProvider provider) {
        this.email = email;
        this.password = password;
        this.name = name;
        this.provider = provider;
        this.emailVerified = false;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getZaloId() { return zaloId; }
    public void setZaloId(String zaloId) { this.zaloId = zaloId; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public boolean isEmailVerified() { return emailVerified; }
    public void setEmailVerified(boolean emailVerified) { this.emailVerified = emailVerified; }
    public String getVerificationToken() { return verificationToken; }
    public void setVerificationToken(String verificationToken) { this.verificationToken = verificationToken; }
    public LocalDateTime getVerificationTokenExpiry() { return verificationTokenExpiry; }
    public void setVerificationTokenExpiry(LocalDateTime verificationTokenExpiry) { this.verificationTokenExpiry = verificationTokenExpiry; }
    public AuthProvider getProvider() { return provider; }
    public void setProvider(AuthProvider provider) { this.provider = provider; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getAvatar() { return avatar; }
    public void setAvatar(String avatar) { this.avatar = avatar; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
