package com.hospital.backend.encounter.common;

import org.springframework.http.HttpStatus;

import java.util.List;

/**
 * 진료·처방·검사 영역(encounter, order)의 업무 오류. docs/api/README.md 3장의 오류 응답 형식으로 바뀐다.
 * 공통 오류 처리(global)가 생기면 그쪽 예외로 옮긴다.
 */
public class ClinicalException extends RuntimeException {
    public record Field(String field, String reason) {}
    public record ErrorBody(String code, String message, List<Field> fields, Object details) {}

    private final HttpStatus status;
    private final ErrorBody error;

    public ClinicalException(HttpStatus status, String code, String message, Object details) {
        this(status, new ErrorBody(code, message, null, details));
    }

    private ClinicalException(HttpStatus status, ErrorBody error) {
        super(error.message());
        this.status = status;
        this.error = error;
    }

    public static ClinicalException invalid(String field, String reason) {
        return invalid(List.of(new Field(field, reason)));
    }

    public static ClinicalException invalid(List<Field> fields) {
        return new ClinicalException(HttpStatus.BAD_REQUEST,
                new ErrorBody("VALIDATION_FAILED", "입력값을 확인하세요.", List.copyOf(fields), null));
    }

    public static ClinicalException unauthenticated() {
        return new ClinicalException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "로그인이 필요합니다.", null);
    }

    public static ClinicalException forbidden(String message) {
        return new ClinicalException(HttpStatus.FORBIDDEN, "FORBIDDEN", message, null);
    }

    public static ClinicalException notFound(String message) {
        return new ClinicalException(HttpStatus.NOT_FOUND, "NOT_FOUND", message, null);
    }

    public static ClinicalException invalidStatus(String message, Object details) {
        return new ClinicalException(HttpStatus.CONFLICT, "INVALID_STATUS", message, details);
    }

    public HttpStatus status() { return status; }
    public ErrorBody error() { return error; }
}
