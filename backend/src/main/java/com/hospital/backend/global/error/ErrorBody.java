package com.hospital.backend.global.error;

import java.util.List;

public record ErrorBody(String code, String message, List<FieldReason> fields, Object details) {
    public record FieldReason(String field, String reason) {}

    public static ErrorBody invalid(List<FieldReason> fields) {
        return new ErrorBody("VALIDATION_FAILED", "입력값을 확인하세요.", fields, null);
    }
}
