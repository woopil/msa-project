package com.demo.memberservice.dto;

import java.time.LocalDateTime;

public record MemberManagementResponse(
        Long id,
        String loginId,
        String name,
        String email,
        String role,
        String status,
        boolean suspended,
        LocalDateTime createdAt,
        LocalDateTime suspendedAt,
        String suspensionReason,
        LocalDateTime deletedAt,
        String deleteReason,
        LocalDateTime updatedAt
) {}
