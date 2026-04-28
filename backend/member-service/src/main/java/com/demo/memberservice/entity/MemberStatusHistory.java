package com.demo.memberservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "member_status_history")
public class MemberStatusHistory {

    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private MemberStatusAction action;

    @Column(length = 500)
    private String reason;

    @Column(nullable = false)
    private Long actorMemberId;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected MemberStatusHistory() {}

    public MemberStatusHistory(
            Member member,
            MemberStatusAction action,
            String reason,
            Long actorMemberId
    ) {
        this.member = member;
        this.action = action;
        this.reason = reason;
        this.actorMemberId = actorMemberId;
    }

    @PrePersist
    public void prePersist() {
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Member getMember() {
        return member;
    }

    public MemberStatusAction getAction() {
        return action;
    }

    public String getReason() {
        return reason;
    }

    public Long getActorMemberId() {
        return actorMemberId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
