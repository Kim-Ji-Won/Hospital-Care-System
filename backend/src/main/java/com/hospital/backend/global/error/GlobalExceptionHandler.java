package com.hospital.backend.global.error;

import com.hospital.backend.global.error.ErrorBody.FieldReason;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.JacksonException;

import java.util.List;

/** 모든 오류를 { code, message, fields, details } 한 형식으로 돌려준다. DB 오류 문구는 밖으로 내보내지 않는다. */
@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler
    ResponseEntity<ErrorBody> api(ApiException ex) {
        return ResponseEntity.status(ex.status()).body(new ErrorBody(ex.code(), ex.getMessage(), ex.fields(), ex.details()));
    }

    @ExceptionHandler
    ResponseEntity<ErrorBody> invalidBody(MethodArgumentNotValidException ex) {
        var fields = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> new FieldReason(e.getField(), e.getDefaultMessage())).toList();
        return badRequest(fields);
    }

    @ExceptionHandler
    ResponseEntity<ErrorBody> unreadable(HttpMessageNotReadableException ex) {
        // 날짜 형식 오류처럼 어느 필드인지 알 수 있으면 그 필드 이름으로 알려준다
        for (Throwable c = ex.getCause(); c != null; c = c.getCause()) {
            if (c instanceof JacksonException je && !je.getPath().isEmpty()) {
                var field = je.getPath().getLast().getPropertyName();
                if (field != null) return badRequest(List.of(new FieldReason(field, "형식이 올바르지 않습니다.")));
            }
        }
        return badRequest(List.of(new FieldReason("body", "요청 본문 형식이 올바르지 않습니다.")));
    }

    @ExceptionHandler
    ResponseEntity<ErrorBody> missingParam(MissingServletRequestParameterException ex) {
        return badRequest(List.of(new FieldReason(ex.getParameterName(), "필수값입니다.")));
    }

    @ExceptionHandler
    ResponseEntity<ErrorBody> typeMismatch(MethodArgumentTypeMismatchException ex) {
        return badRequest(List.of(new FieldReason(ex.getName(), "형식이 올바르지 않습니다.")));
    }

    /** 405, 404(없는 주소) 같은 Spring 기본 오류는 상태만 살리고, 나머지는 500. 원인 문구는 로그에만 남긴다. */
    @ExceptionHandler
    ResponseEntity<ErrorBody> unknown(Exception ex) {
        if (ex instanceof ErrorResponse spring) {
            var status = HttpStatus.valueOf(spring.getStatusCode().value());
            String code = switch (status) {
                case NOT_FOUND -> "NOT_FOUND";
                case BAD_REQUEST -> "VALIDATION_FAILED";
                default -> status.name();
            };
            // ResponseStatusException(status, "사유")의 사유는 살린다
            var detail = spring.getBody().getDetail();
            var message = ex instanceof ResponseStatusException && detail != null ? detail : status.getReasonPhrase();
            return ResponseEntity.status(status).body(new ErrorBody(code, message, null, null));
        }
        log.error("처리하지 못한 오류", ex);
        return ResponseEntity.internalServerError()
                .body(new ErrorBody("INTERNAL_ERROR", "잠시 후 다시 시도하세요.", null, null));
    }

    private static ResponseEntity<ErrorBody> badRequest(List<FieldReason> fields) {
        return ResponseEntity.badRequest().body(ErrorBody.invalid(fields));
    }
}
