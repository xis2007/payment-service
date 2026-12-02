package com.demo.payment_service.common.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record AuthorizationResponse(
        String transactionId,
        String status,          // "AUTHORIZED", "CAPTURED", "DECLINED"
        String responseCode,    // Industry ISO-8583 style code: "00" = Approved, "51" = Insufficient Funds, "14" = Invalid Card
        String authCode,        // 6-character approval code printed on receipts (e.g., "A48291"), null if declined
        String message,         // Human-readable message for terminal screen (e.g., "Approved" or "Insufficient funds")
        BigDecimal amount,
        String currency,
        String maskedCardNumber,
        Instant timestamp
) implements ApiResponse {}