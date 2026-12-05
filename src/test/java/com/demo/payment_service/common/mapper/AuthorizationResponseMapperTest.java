package com.demo.payment_service.common.mapper;

import static org.junit.jupiter.api.Assertions.*;

import com.demo.payment_service.common.constants.AuthStatus;
import com.demo.payment_service.common.dto.AuthorizationResponse;
import com.demo.payment_service.common.dto.NetworkAuthorizationResponse;
import com.demo.payment_service.common.dto.ValidatedCardInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthorizationResponseMapperTest {

    private AuthorizationResponseMapper mapper;
    private ValidatedCardInfo verifiedCardInfo;

    @BeforeEach
    void setUp() {
        mapper = new AuthorizationResponseMapper();
        verifiedCardInfo = mock(ValidatedCardInfo.class);
        when(verifiedCardInfo.maskedPan()).thenReturn("453201******0366");
    }

    @Test
    @DisplayName("Should map authorized network response with explicit message")
    void toTerminalResponse_AuthorizedWithExplicitMessage() {
        Instant now = Instant.parse("2026-12-05T03:00:00Z");
        NetworkAuthorizationResponse networkResponse = new NetworkAuthorizationResponse(
                "req-001",
                "txn-001",
                "corr-001",
                "123456789012",
                AuthStatus.AUTHORIZED,
                "00",
                "Approved by issuer",
                "A48291",
                new BigDecimal("125.50"),
                "TWD",
                now
        );

        AuthorizationResponse result = mapper.toTerminalResponse(networkResponse, verifiedCardInfo);

        assertEquals("txn-001", result.transactionId());
        assertEquals("AUTHORIZED", result.status());
        assertEquals("00", result.responseCode());
        assertEquals("A48291", result.authCode());
        assertEquals("Approved by issuer", result.message());
        assertEquals(new BigDecimal("125.50"), result.amount());
        assertEquals("TWD", result.currency());
        assertEquals("453201******0366", result.maskedCardNumber());
        assertEquals(now, result.timestamp());
    }

    @Test
    @DisplayName("Should fallback to 'Authorized' when status is AUTHORIZED and message is blank")
    void toTerminalResponse_AuthorizedWithBlankMessageFallback() {
        NetworkAuthorizationResponse networkResponse = new NetworkAuthorizationResponse(
                "req-002",
                "txn-002",
                "corr-002",
                "123456789013",
                AuthStatus.AUTHORIZED,
                "00",
                "   ",
                "B91827",
                new BigDecimal("50.00"),
                "USD",
                Instant.now()
        );

        AuthorizationResponse result = mapper.toTerminalResponse(networkResponse, verifiedCardInfo);

        assertEquals("AUTHORIZED", result.status());
        assertEquals("Authorized", result.message());
    }

    @Test
    @DisplayName("Should fallback to 'Declined' when status is DECLINED and message is null")
    void toTerminalResponse_DeclinedWithNullMessageFallback() {
        NetworkAuthorizationResponse networkResponse = new NetworkAuthorizationResponse(
                "req-003",
                "txn-003",
                "corr-003",
                "123456789014",
                AuthStatus.DECLINED,
                "51",
                null,
                null,
                BigDecimal.ZERO,
                "TWD",
                Instant.now()
        );

        AuthorizationResponse result = mapper.toTerminalResponse(networkResponse, verifiedCardInfo);

        assertEquals("DECLINED", result.status());
        assertEquals("51", result.responseCode());
        assertNull(result.authCode());
        assertEquals("Declined", result.message());
        assertEquals(BigDecimal.ZERO, result.amount());
    }
}
