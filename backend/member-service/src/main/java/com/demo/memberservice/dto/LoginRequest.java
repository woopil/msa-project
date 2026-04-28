package com.demo.memberservice.dto;

public record LoginRequest(
        String loginId,
        String password
) {}
