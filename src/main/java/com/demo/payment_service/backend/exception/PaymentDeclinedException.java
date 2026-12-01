package com.demo.payment_service.backend.exception;

import com.demo.payment_service.common.constants.AuthResponseCode;

public class PaymentDeclinedException extends RuntimeException {
    private final AuthResponseCode responseCode;

    public PaymentDeclinedException(AuthResponseCode responseCode, String message) {
        super(message);
        this.responseCode = responseCode;
    }

    public AuthResponseCode getResponseCode() {
        return responseCode;
    }
}
