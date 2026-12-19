package com.finmate.FinMate.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "app_users")
public class AppUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "zalo_id", nullable = false, unique = true)
    private String zaloId;

    @Column(nullable = false)
    private String name;

    @Column(length = 1000)
    private String avatar;

    @Column(length = 20)
    private String phone;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public AppUser() {}

    public AppUser(String zaloId, String name, String avatar) {
        this.zaloId = zaloId;
        this.name = name;
        this.avatar = avatar;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getZaloId() { return zaloId; }
    public void setZaloId(String zaloId) { this.zaloId = zaloId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getAvatar() { return avatar; }
    public void setAvatar(String avatar) { this.avatar = avatar; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
