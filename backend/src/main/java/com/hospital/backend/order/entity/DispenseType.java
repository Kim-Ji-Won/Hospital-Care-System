package com.hospital.backend.order.entity;

import com.hospital.backend.encounter.common.KoreanEnum;
import com.hospital.backend.encounter.common.KoreanEnumConverter;

/** 처방전.처방구분 */
public enum DispenseType implements KoreanEnum {
    IN_HOUSE("원내"), OUTSIDE("원외");

    private final String label;

    DispenseType(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }

    @jakarta.persistence.Converter(autoApply = true)
    public static class DbConverter extends KoreanEnumConverter<DispenseType> {
        public DbConverter() {
            super(DispenseType.class);
        }
    }
}
