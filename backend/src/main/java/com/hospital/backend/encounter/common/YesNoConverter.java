package com.hospital.backend.encounter.common;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** CHAR(1) 'Y'/'N' ↔ boolean. 진단.주진단여부에 쓴다. */
@Converter
public class YesNoConverter implements AttributeConverter<Boolean, String> {
    @Override
    public String convertToDatabaseColumn(Boolean value) {
        return value == null ? null : (value ? "Y" : "N");
    }

    @Override
    public Boolean convertToEntityAttribute(String value) {
        return value == null ? null : "Y".equals(value);
    }
}
