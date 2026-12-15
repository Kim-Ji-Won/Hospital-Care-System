package com.hospital.backend.order.dto;

import com.hospital.backend.encounter.dto.PatientSummary;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 의료진 화면(4-1~4-3)의 검사 객체 (docs/api/04-order.md). */
public record ExamView(
        int examId, String status, String examCode, String examName, String category,
        String referenceRange, String unit, PatientSummary patient, int encounterId,
        int requestDoctorId, String requestDoctorName, LocalDateTime requestedAt, LocalDateTime performedAt,
        BigDecimal resultValue, String resultFlag, String readingNote, Integer readerId, String readerName) {}
