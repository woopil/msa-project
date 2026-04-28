package com.demo.boardservice.dto;

import java.time.LocalDateTime;

public record PopupResponse(
        Long id,
        String title,
        String content,
        boolean active,
        String audience,
        String createdByLoginId,
        LocalDateTime displayFrom,
        LocalDateTime displayUntil,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
