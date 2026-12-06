package com.demo.payment_service.backend.exception;

import com.demo.payment_service.common.dto.ErrorResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpectedException(Exception ex) {
        log.error("Unhandled unexpected exception occurred", ex);
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponse(
                        Integer.toString(HttpStatus.INTERNAL_SERVER_ERROR.value()),
                        "INTERNAL_ERROR",
                        "An unexpected error occurred",
                        Instant.now()
                ));
    }

    @ExceptionHandler(AuthorizationException.class)
    public ResponseEntity<ErrorResponse> handleBusinessException(AuthorizationException ex) {
        if (ex.getHttpStatus().is5xxServerError()) {
            log.error("[{}] Authorization system error | responseCode={} | message={}",
                    ex.getRequestId(), ex.getResponseCode(), ex.getMessage(), ex);
        } else {
            log.warn("[{}] Authorization rejected | responseCode={} | message={}",
                    ex.getRequestId(), ex.getResponseCode(), ex.getMessage());
        }
        return ResponseEntity
                .status(ex.getHttpStatus())
                .body(new ErrorResponse(
                        ex.getRequestId(),
                        ex.getResponseCode().toString(),
                        ex.getMessage(),
                        Instant.now()
                ));
    }
}