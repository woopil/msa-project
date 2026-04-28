package com.demo.memberservice.dto;

import java.time.LocalDateTime;

public record MemberStatusHistoryResponse(
        Long id,
        Long memberId,
        String action,
        String reason,
        Long actorMemberId,
        String actorName,
        LocalDateTime createdAt
) {}
