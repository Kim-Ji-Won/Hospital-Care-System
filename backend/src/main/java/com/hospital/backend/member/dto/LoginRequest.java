package com.hospital.backend.member.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record LoginRequest(
        @NotBlank @Pattern(regexp = "환자|의료진", message = "'환자' 또는 '의료진'이어야 합니다.") String accountType,
        @NotBlank String loginId,
        @NotBlank String password) {}
