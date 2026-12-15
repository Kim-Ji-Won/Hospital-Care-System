package com.hospital.backend.global.error;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GlobalExceptionHandlerTest {
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void responseStatusExceptionKeepsReason() {
        var res = handler.unknown(new ResponseStatusException(HttpStatus.BAD_REQUEST, "수량을 확인하세요"));
        assertEquals(400, res.getStatusCode().value());
        assertEquals("VALIDATION_FAILED", res.getBody().code());
        assertEquals("수량을 확인하세요", res.getBody().message());

        var noReason = handler.unknown(new ResponseStatusException(HttpStatus.CONFLICT));
        assertEquals("CONFLICT", noReason.getBody().code());
        assertEquals("Conflict", noReason.getBody().message());
    }
}
