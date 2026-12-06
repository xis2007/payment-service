package com.demo.payment_service.backend.exception;

import com.demo.payment_service.common.constants.AuthResponseCode;
import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class AuthorizationException extends RuntimeException {
    private final String requestId;
    private final AuthResponseCode responseCode;
    private final HttpStatus httpStatus;

    public AuthorizationException(
            HttpStatus httpStatus,
            AuthResponseCode responseCode,
            String requestId,
            String message

    ) {
        super(message);
        this.httpStatus = httpStatus;
        this.requestId = requestId;
        this.responseCode = responseCode;

    }
}
