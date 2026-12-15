package com.hospital.backend.encounter.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 3-1 진료 기록 저장 요청 (docs/api/03-encounter.md). 칸 하나로 판단되는 규칙은 여기서,
 * 외래·회진에 따라 달라지는 규칙과 코드 존재 확인은 EncounterCommandService에서 검사한다.
 * 오류 칸 이름은 prescriptions[0].items[1].dose 처럼 나온다.
 */
public record EncounterCreateRequest(
        Integer reservationId,
        Integer admissionId,
        LocalDateTime encounterAt,
        @Size(max = 2000, message = "증상은 2,000자 이내로 입력하세요.") String symptom,
        @NotBlank(message = "소견을 입력하세요.") @Size(max = 2000, message = "소견은 2,000자 이내로 입력하세요.") String finding,
        @Valid List<DiagnosisInput> diagnoses,
        @Valid List<PrescriptionInput> prescriptions,
        @Valid List<ExamInput> exams,
        Boolean admissionDecided) {

    public List<DiagnosisInput> diagnosesOrEmpty() { return diagnoses == null ? List.of() : diagnoses; }
    public List<PrescriptionInput> prescriptionsOrEmpty() { return prescriptions == null ? List.of() : prescriptions; }
    public List<ExamInput> examsOrEmpty() { return exams == null ? List.of() : exams; }

    public record DiagnosisInput(
            @NotBlank(message = "질병코드를 고르세요.") String diseaseCode,
            @NotNull(message = "주진단 여부를 정하세요.") Boolean isPrimary) {}

    public record PrescriptionInput(
            @NotNull(message = "처방구분을 고르세요.") @Pattern(regexp = "원내|원외", message = "원내 또는 원외를 고르세요.") String dispenseType,
            @NotEmpty(message = "약품을 1개 이상 넣으세요.") @Valid List<ItemInput> items) {}

    public record ItemInput(
            @NotBlank(message = "약품을 고르세요.") String drugCode,
            @NotNull(message = "1회 투여량을 입력하세요.")
            @DecimalMin(value = "0", inclusive = false, message = "1회 투여량은 0보다 커야 합니다.")
            @DecimalMax(value = "9999.99", message = "1회 투여량은 9999.99 이하로 입력하세요.")
            @Digits(integer = 4, fraction = 2, message = "1회 투여량은 소수 둘째 자리까지 입력하세요.") BigDecimal dose,
            @NotNull(message = "1일 투여횟수를 입력하세요.") @Min(value = 1, message = "1일 투여횟수는 1 이상입니다.") Integer timesPerDay,
            @NotNull(message = "투약일수를 입력하세요.") @Min(value = 1, message = "투약일수는 1 이상입니다.") Integer durationDays,
            @NotBlank(message = "복용 지시를 입력하세요.") @Size(max = 100, message = "복용 지시는 100자 이내로 입력하세요.") String instruction) {}

    public record ExamInput(@NotBlank(message = "검사를 고르세요.") String examCode) {}
}
