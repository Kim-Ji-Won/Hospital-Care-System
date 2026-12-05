package com.hospital.backend.order.entity;

import com.hospital.backend.encounter.common.KoreanEnum;
import com.hospital.backend.encounter.common.KoreanEnumConverter;

/** 검사.검사상태. 요청 → 시행 → 완료 순서로만 바뀐다. */
public enum ExamStatus implements KoreanEnum {
    REQUESTED("요청"), PERFORMED("시행"), COMPLETED("완료");

    private final String label;

    ExamStatus(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }

    @jakarta.persistence.Converter(autoApply = true)
    public static class DbConverter extends KoreanEnumConverter<ExamStatus> {
        public DbConverter() {
            super(ExamStatus.class);
        }
    }
}
