package com.demo.memberservice.entity;

public enum Role {
    ADMIN,
    MANAGER,
    USER;

    public static Role from(String role) {
        if (role == null) {
            return USER;
        }

        try {
            return Role.valueOf(role.toUpperCase());
        } catch (IllegalArgumentException e) {
            return USER;
        }
    }

    public boolean isAdmin() {
        return this == ADMIN;
    }

    public boolean canManageMembers() {
        return this == ADMIN || this == MANAGER;
    }
}
