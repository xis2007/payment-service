package com.demo.payment_service.common.dto;

import java.time.Instant;

public record ErrorResponse(
        String requestId,
        String responseCode,
        String message,
        Instant timestamp
) implements ApiResponse {}
