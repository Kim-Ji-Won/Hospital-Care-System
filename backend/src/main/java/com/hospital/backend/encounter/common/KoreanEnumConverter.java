package com.hospital.backend.encounter.common;

import jakarta.persistence.AttributeConverter;

/** 한글 ENUM ↔ DB 값. 열거형마다 이 클래스를 상속한 @Converter(autoApply = true)를 둔다. */
public abstract class KoreanEnumConverter<E extends Enum<E> & KoreanEnum> implements AttributeConverter<E, String> {
    private final Class<E> type;

    protected KoreanEnumConverter(Class<E> type) {
        this.type = type;
    }

    @Override
    public String convertToDatabaseColumn(E value) {
        return value == null ? null : value.label();
    }

    @Override
    public E convertToEntityAttribute(String label) {
        if (label == null) return null;
        return KoreanEnum.find(type, label)
                .orElseThrow(() -> new IllegalStateException(type.getSimpleName() + "에 없는 값: " + label));
    }
}
