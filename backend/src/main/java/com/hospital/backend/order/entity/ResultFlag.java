package com.hospital.backend.order.entity;

import com.hospital.backend.encounter.common.KoreanEnum;
import com.hospital.backend.encounter.common.KoreanEnumConverter;

/** 검사.판정 */
public enum ResultFlag implements KoreanEnum {
    NORMAL("정상"), ABNORMAL("이상");

    private final String label;

    ResultFlag(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }

    @jakarta.persistence.Converter(autoApply = true)
    public static class DbConverter extends KoreanEnumConverter<ResultFlag> {
        public DbConverter() {
            super(ResultFlag.class);
        }
    }
}
