package com.demo.memberservice.entity;

public enum MemberStatus {
    ACTIVE,
    SUSPENDED,
    DELETED;

    public static MemberStatus from(String status) {
        if (status == null || status.isBlank()) {
            return ACTIVE;
        }

        try {
            return MemberStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            return ACTIVE;
        }
    }
}
