package com.hospital.backend.member.dto;

import com.fasterxml.jackson.annotation.JsonUnwrapped;

import java.time.LocalDateTime;

/** 1-6 환자 정보 (의료진용). 기본 정보에 최근 진료·다음 예약·입원 중 여부를 붙인다. */
public record PatientDetail(@JsonUnwrapped PatientProfile profile, LastEncounter lastEncounter,
                            NextReservation nextReservation, CurrentAdmission currentAdmission) {
    public record LastEncounter(int encounterId, LocalDateTime encounterAt, String encounterType,
                                String departmentName, String primaryDiseaseName) {}

    public record NextReservation(int reservationId, LocalDateTime appointmentAt, String departmentName,
                                  String doctorName) {}

    public record CurrentAdmission(int admissionId, int roomNo, String ward, LocalDateTime admittedAt) {}
}
