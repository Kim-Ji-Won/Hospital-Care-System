package com.hospital.backend.member.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** birthDate 범위(1900-01-01 ~ 어제)는 오늘 날짜가 필요해 서비스에서 검사한다. */
public record SignupRequest(
        @NotBlank @Size(max = 50, message = "50자 이내로 입력하세요.") String name,
        @NotNull LocalDate birthDate,
        @NotNull @Pattern(regexp = "남|여", message = "'남' 또는 '여'여야 합니다.") String gender,
        @NotNull @Pattern(regexp = "(?=.*[0-9])[0-9-]{1,20}", message = "숫자와 하이픈만, 20자 이내로 입력하세요.") String phone,
        @NotNull @Pattern(regexp = "[A-Za-z0-9]{4,20}", message = "영문·숫자 4~20자로 입력하세요.") String loginId,
        // ASCII만 받는다: BCrypt는 72바이트가 넘으면 예외를 던진다 (한글은 글자당 3바이트)
        @NotNull @Pattern(regexp = "(?=.*[A-Za-z])(?=.*[0-9])[\\x20-\\x7E]{8,64}",
                message = "영문과 숫자를 모두 넣어 8~64자로 입력하세요. (영문·숫자·기호만)")
        String password) {}
