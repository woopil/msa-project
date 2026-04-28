package com.demo.memberservice.dto;

public record SignupRequest(
        String loginId,
        String password,
        String name,
        String email
) {}
