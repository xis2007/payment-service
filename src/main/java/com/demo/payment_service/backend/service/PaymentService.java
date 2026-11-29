package com.demo.payment_service.backend.service;

import com.demo.payment_service.common.constants.AuthResponseCode;
import com.demo.payment_service.common.constants.AuthStatus;
import com.demo.payment_service.common.constants.Currency;
import com.demo.payment_service.common.dto.PaymentRequest;
import com.demo.payment_service.common.dto.PaymentResponse;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Date;

@Service
public class PaymentService {
    public PaymentResponse authorize(PaymentRequest request) {
        // TODO implement authorization logic
        return new PaymentResponse(
                "T123",
                AuthStatus.AUTHORIZED.toString(),
                AuthResponseCode.APPROVED.getCode(),
                "A48291",
                AuthResponseCode.APPROVED.getDefaultMessage(),
                new BigDecimal(29) ,
                Currency.USD.toString(),
                "****-****-****-1234",
                new Date().toInstant()
        );
    }
}
