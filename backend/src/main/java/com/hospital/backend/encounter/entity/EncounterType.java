package com.hospital.backend.encounter.entity;

import com.hospital.backend.encounter.common.KoreanEnum;
import com.hospital.backend.encounter.common.KoreanEnumConverter;

/** 진료.진료구분. 입원은 회진. */
public enum EncounterType implements KoreanEnum {
    OUTPATIENT("외래"), INPATIENT("입원");

    private final String label;

    EncounterType(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }

    @jakarta.persistence.Converter(autoApply = true)
    public static class DbConverter extends KoreanEnumConverter<EncounterType> {
        public DbConverter() {
            super(EncounterType.class);
        }
    }
}
