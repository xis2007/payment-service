package com.demo.payment_service.common.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record NetworkAuthorizationRequest(
        String requestId,
        String transactionId,
        String cardNumber,
        String expiryDate,
        String cardholderName,
        BigDecimal amount,
        String currency,
        String terminalId,
        String merchantId,
        String correlationId,
        String transactionType
) {}