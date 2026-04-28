package com.demo.boardservice.dto;


public record MemberClientResponse(
        Long id,
        String loginId,
        String name,
        String email
) {
}

