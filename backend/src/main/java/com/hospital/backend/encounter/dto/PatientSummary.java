package com.hospital.backend.encounter.dto;

import java.time.LocalDate;

/** docs/api/README.md 공통 객체의 환자 요약. */
public record PatientSummary(int patientId, String name, LocalDate birthDate, String gender) {}
