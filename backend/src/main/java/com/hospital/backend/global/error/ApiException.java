package com.hospital.backend.global.error;

import org.springframework.http.HttpStatus;

import java.util.List;

/** 서비스에서 던지면 GlobalExceptionHandler가 공통 오류 형식으로 바꿔 준다. */
public class ApiException extends RuntimeException {
    private final HttpStatus status;
    private final String code;
    private final Object details;
    private List<ErrorBody.FieldReason> fields;

    public ApiException(HttpStatus status, String code, String message, Object details) {
        super(message);
        this.status = status;
        this.code = code;
        this.details = details;
    }

    public ApiException(HttpStatus status, String code, String message) {
        this(status, code, message, null);
    }

    /** 400 VALIDATION_FAILED. 어노테이션으로 못 거르는 칸 검사(예: 날짜 범위)에 쓴다. */
    public static ApiException invalid(String field, String reason) {
        var ex = new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "입력값을 확인하세요.");
        ex.fields = List.of(new ErrorBody.FieldReason(field, reason));
        return ex;
    }

    public static ApiException unauthenticated() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "로그인이 필요합니다.");
    }

    public static ApiException forbidden() {
        return new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "권한이 없습니다.");
    }

    public static ApiException notFound(String message) {
        return new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", message);
    }

    public static ApiException conflict(String code, String message) {
        return new ApiException(HttpStatus.CONFLICT, code, message);
    }

    public HttpStatus status() { return status; }
    public String code() { return code; }
    public Object details() { return details; }
    public List<ErrorBody.FieldReason> fields() { return fields; }
}
