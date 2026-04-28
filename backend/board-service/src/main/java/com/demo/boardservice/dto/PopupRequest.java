package com.demo.boardservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record PopupRequest(
        @NotBlank(message = "제목은 필수입니다.")
        @Size(max = 120, message = "제목은 120자 이하로 입력해 주세요.")
        String title,

        @NotBlank(message = "내용은 필수입니다.")
        @Size(max = 2000, message = "내용은 2000자 이하로 입력해 주세요.")
        String content,

        boolean active,
        String audience,
        LocalDateTime displayFrom,
        LocalDateTime displayUntil
) {
}
