package com.demo.payment_service.common.dto;

import java.math.BigDecimal;

public record AuthorizationRequest(
        String cardNumber,
        String expiryDate,
        String cvv,
        String cardholderName,
        BigDecimal amount,
        String currency,
        String terminalId,
        String merchantId,
        String idempotencyKey
) {}
