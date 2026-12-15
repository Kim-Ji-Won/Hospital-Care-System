package com.hospital.backend.encounter.common;

import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Arrays;
import java.util.Optional;

/**
 * DB ENUM 값이 한글인 열거형. JSON에도 한글 값이 그대로 나간다(docs/api/README.md ENUM 값).
 * 공통 변환기(global/converter)가 생기면 그쪽으로 옮긴다.
 */
public interface KoreanEnum {
    @JsonValue
    String label();

    static <E extends Enum<E> & KoreanEnum> Optional<E> find(Class<E> type, String label) {
        return Arrays.stream(type.getEnumConstants()).filter(e -> e.label().equals(label)).findFirst();
    }
}
