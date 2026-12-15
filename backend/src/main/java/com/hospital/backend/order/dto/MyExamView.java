package com.hospital.backend.order.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 4-4 내 검사 결과의 한 항목. '완료' 검사만 나온다. */
public record MyExamView(
        int examId, String examCode, String examName, String category, String referenceRange, String unit,
        BigDecimal resultValue, String resultFlag, String readingNote, String readerName,
        LocalDateTime performedAt, int encounterId, LocalDateTime encounterAt) {}
