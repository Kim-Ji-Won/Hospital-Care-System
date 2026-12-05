package com.hospital.backend.encounter.common;

import com.hospital.backend.encounter.common.ClinicalException.ErrorBody;
import com.hospital.backend.encounter.common.ClinicalException.Field;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;

/** encounter·order 패키지의 컨트롤러에만 적용된다. 다른 담당자 API에는 영향이 없다. */
@RestControllerAdvice(basePackages = {"com.hospital.backend.encounter", "com.hospital.backend.order"})
public class ClinicalExceptionHandler {

    @ExceptionHandler
    ResponseEntity<ErrorBody> clinical(ClinicalException ex) {
        return ResponseEntity.status(ex.status()).body(ex.error());
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    ErrorBody invalidFields(MethodArgumentNotValidException ex) {
        var fields = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> new Field(error.getField(), error.getDefaultMessage())).toList();
        return new ErrorBody("VALIDATION_FAILED", "입력값을 확인하세요.", fields, null);
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    ErrorBody unreadable(HttpMessageNotReadableException ex) {
        return new ErrorBody("VALIDATION_FAILED", "입력값을 확인하세요.",
                List.of(new Field("body", "요청 형식을 확인하세요.")), null);
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    ErrorBody typeMismatch(MethodArgumentTypeMismatchException ex) {
        return new ErrorBody("VALIDATION_FAILED", "입력값을 확인하세요.",
                List.of(new Field(ex.getName(), "형식을 확인하세요.")), null);
    }
}
