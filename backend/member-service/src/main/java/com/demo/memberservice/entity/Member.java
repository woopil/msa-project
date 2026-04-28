package com.demo.memberservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.CascadeType;
import jakarta.persistence.FetchType;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "members")
public class Member {

    @Id
    @GeneratedValue
    private Long id;

    @Column(unique = true, length = 20)
    private String loginId;

    @Column(nullable = false, length = 60)
    private String password;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private Role role;

    @Column(nullable = false, length = 20, columnDefinition = "varchar(20) default 'ACTIVE'")
    @Enumerated(EnumType.STRING)
    private MemberStatus status = MemberStatus.ACTIVE;

    private LocalDateTime suspendedAt;

    @Column(length = 500)
    private String suspensionReason;

    private LocalDateTime deletedAt;

    @OneToOne(mappedBy = "member", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private MemberProfile profile;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;


    protected Member() {}

    public Member(String loginId, String password, String name, String email, Role role) {
        this.loginId = loginId;
        this.password = password;
        this.role = role;
        this.profile = new MemberProfile(this, name, email);
    }

    public void updateRole(Role role) {
        this.role = role;
    }

    public void updateSuspended(boolean suspended, String reason) {
        this.status = suspended ? MemberStatus.SUSPENDED : MemberStatus.ACTIVE;
        this.suspendedAt = suspended ? LocalDateTime.now() : null;
        this.suspensionReason = suspended ? reason : null;
    }

    public void softDelete() {
        this.status = MemberStatus.DELETED;
        this.suspendedAt = null;
        this.suspensionReason = null;
        this.deletedAt = LocalDateTime.now();
    }

    public void restore() {
        this.status = MemberStatus.ACTIVE;
        this.suspendedAt = null;
        this.suspensionReason = null;
        this.deletedAt = null;
    }

    @PrePersist
    public void prePersist() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getLoginId() {
        return loginId;
    }

    public String getPassword() {
        return password;
    }

    public String getName() {
        return profile == null ? "" : profile.getName();
    }

    public String getEmail() {
        return profile == null ? "" : profile.getEmail();
    }

    public Role getRole() {
        return role;
    }

    public MemberStatus getStatus() {
        return status == null ? MemberStatus.ACTIVE : status;
    }

    public boolean isSuspended() {
        return getStatus() == MemberStatus.SUSPENDED;
    }

    public boolean isDeleted() {
        return getStatus() == MemberStatus.DELETED;
    }

    public LocalDateTime getSuspendedAt() {
        return suspendedAt;
    }

    public String getSuspensionReason() {
        return suspensionReason;
    }

    public LocalDateTime getDeletedAt() {
        return deletedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
