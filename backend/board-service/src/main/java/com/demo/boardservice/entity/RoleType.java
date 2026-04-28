package com.demo.boardservice.entity;

public enum RoleType {
    ADMIN,
    MANAGER,
    USER;

    public static RoleType from(String role) {
        if (role == null) {
            return USER;
        }

        try {
            return RoleType.valueOf(role.toUpperCase());
        } catch (IllegalArgumentException e) {
            return USER;
        }
    }

    public boolean isAdmin() {
        return this == ADMIN;
    }

    public boolean canManagePopups() {
        return this == ADMIN || this == MANAGER;
    }
}
