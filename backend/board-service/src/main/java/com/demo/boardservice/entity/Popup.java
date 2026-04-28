package com.demo.boardservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "popups")
public class Popup {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(nullable = false)
    private boolean active = true;

    @Column(nullable = false, length = 20, columnDefinition = "varchar(20) default 'ALL'")
    @Enumerated(EnumType.STRING)
    private PopupAudience audience = PopupAudience.ALL;

    @Column(length = 100, updatable = false)
    private String createdByLoginId;

    private LocalDateTime displayFrom;

    private LocalDateTime displayUntil;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    protected Popup() {
    }

    public Popup(
            String title,
            String content,
            boolean active,
            PopupAudience audience,
            String createdByLoginId,
            LocalDateTime displayFrom,
            LocalDateTime displayUntil
    ) {
        this.title = title;
        this.content = content;
        this.active = active;
        this.audience = audience;
        this.createdByLoginId = createdByLoginId;
        this.displayFrom = displayFrom;
        this.displayUntil = displayUntil;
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

    public void update(
            String title,
            String content,
            boolean active,
            PopupAudience audience,
            LocalDateTime displayFrom,
            LocalDateTime displayUntil
    ) {
        this.title = title;
        this.content = content;
        this.active = active;
        this.audience = audience;
        this.displayFrom = displayFrom;
        this.displayUntil = displayUntil;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getContent() {
        return content;
    }

    public boolean isActive() {
        return active;
    }

    public PopupAudience getAudience() {
        return audience == null ? PopupAudience.ALL : audience;
    }

    public String getCreatedByLoginId() {
        return createdByLoginId;
    }

    public LocalDateTime getDisplayFrom() {
        return displayFrom;
    }

    public LocalDateTime getDisplayUntil() {
        return displayUntil;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
