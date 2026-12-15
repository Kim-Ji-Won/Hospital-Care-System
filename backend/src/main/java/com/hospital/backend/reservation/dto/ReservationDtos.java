package com.hospital.backend.reservation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/** 02-reservation.md의 요청·응답 객체. 작은 record가 많아 한 파일에 모았다. */
public final class ReservationDtos {
    private ReservationDtos() {}

    public record CreateReservationRequest(
            @NotBlank String departmentCode,
            @NotNull LocalDateTime appointmentAt,
            @Size(max = 500, message = "500자 이내로 입력하세요.") String symptomNote) {}

    public record BookingDate(LocalDate date, boolean available) {}

    public record BookingSlot(LocalTime time, boolean available, boolean mine) {}

    /** 내 예약 객체 (환자 화면). */
    public record MyReservation(int reservationId, LocalDateTime appointmentAt, String status, String symptomNote,
                                LocalDateTime createdAt, String departmentCode, String departmentName,
                                String departmentLocation, int doctorId, String doctorName, Integer encounterId) {}

    public record PatientSummary(int patientId, String name, LocalDate birthDate, String gender) {}

    /** 예약 항목 (의료진 화면, 박지수 진료 저장의 예약 확인). */
    public record ReservationItem(int reservationId, LocalDateTime appointmentAt, String status, String symptomNote,
                                  PatientSummary patient, int scheduleId, int doctorId, String doctorName,
                                  String departmentCode, String departmentName, Integer encounterId) {}

    /** 휴진 객체 + doctorName. */
    public record DayOffView(int dayOffId, int scheduleId, LocalDate offDate, String reason, int doctorId,
                             String doctorName, String dayOfWeek, LocalTime startTime, LocalTime endTime) {}

    public record DailyReservations(LocalDate date, List<DayOffView> dayOffs, List<ReservationItem> reservations) {}
}
