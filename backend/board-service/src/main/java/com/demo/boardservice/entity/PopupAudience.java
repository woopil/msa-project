package com.demo.boardservice.entity;

public enum PopupAudience {
    ALL,
    LOGIN,
    AUTHENTICATED;

    public static PopupAudience from(String audience) {
        if (audience == null || audience.isBlank()) {
            return ALL;
        }

        try {
            return PopupAudience.valueOf(audience.toUpperCase());
        } catch (IllegalArgumentException e) {
            return ALL;
        }
    }

    public boolean matches(PopupAudience requested) {
        return this == ALL || requested == ALL || this == requested;
    }
}
