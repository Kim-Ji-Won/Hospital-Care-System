package com.hospital.backend.order.dto;

import java.math.BigDecimal;

/** 4-3 검사 결과·판독 입력. 규칙 검사는 ExamService에서 검사분류와 함께 한다. */
public record CompleteExamRequest(BigDecimal resultValue, String resultFlag, String readingNote) {}
