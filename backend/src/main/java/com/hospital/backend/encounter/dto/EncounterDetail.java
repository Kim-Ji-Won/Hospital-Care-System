package com.hospital.backend.encounter.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** 진료 상세 객체 (docs/api/03-encounter.md). 3-2, 3-3이 돌려준다. */
public record EncounterDetail(
        int encounterId, String encounterType, LocalDateTime encounterAt, PatientSummary patient,
        int doctorId, String doctorName, String departmentCode, String departmentName,
        Integer reservationId, Integer admissionId, String symptom, String finding,
        List<Diagnosis> diagnoses, List<Prescription> prescriptions, List<Exam> exams,
        boolean admissionDecided, boolean editable) {

    public record Diagnosis(String diseaseCode, String diseaseName, boolean isPrimary) {}

    public record Prescription(int prescriptionId, String dispenseType, LocalDateTime prescribedAt, List<Item> items) {}

    public record Item(String drugCode, String drugName, String unit, BigDecimal dose, int timesPerDay,
                       int durationDays, String instruction) {}

    public record Exam(int examId, String examCode, String examName, String category, String status,
                       LocalDateTime requestedAt) {}
}
