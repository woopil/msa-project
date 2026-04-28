package com.demo.memberservice.dto;

public record MemberSuspensionRequest(
        boolean suspended,
        String reason
) {}
