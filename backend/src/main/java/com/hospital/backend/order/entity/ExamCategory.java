package com.hospital.backend.order.entity;

import com.hospital.backend.encounter.common.KoreanEnum;
import com.hospital.backend.encounter.common.KoreanEnumConverter;

/** 검사항목.검사분류 */
public enum ExamCategory implements KoreanEnum {
    BLOOD("혈액"), IMAGING("영상"), FUNCTION("기능");

    private final String label;

    ExamCategory(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }

    @jakarta.persistence.Converter(autoApply = true)
    public static class DbConverter extends KoreanEnumConverter<ExamCategory> {
        public DbConverter() {
            super(ExamCategory.class);
        }
    }
}
