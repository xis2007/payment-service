package com.demo.payment_service.backend.service;

import static org.junit.jupiter.api.Assertions.*;

import com.demo.payment_service.backend.exception.AuthorizationException;
import com.demo.payment_service.common.constants.AuthResponseCode;
import com.demo.payment_service.common.constants.CardBrand;
import com.demo.payment_service.common.dto.AuthorizationRequest;
import com.demo.payment_service.common.dto.ValidatedCardInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

class CardValidationServiceTest {

    private CardValidationService service;

    @BeforeEach
    void setUp() {
        service = new CardValidationService();
    }

    private final String requestId = "REQ123456789";

    private AuthorizationRequest validRequest() {
        return new AuthorizationRequest(
                "4111111111111111",
                "12/30",
                "123",
                "John Doe",
                new BigDecimal("100.00"),
                "USD",
                "TERM001",
                "MERCHANT001",
                "IDEMPOTENCY001"
        );
    }

    private AuthorizationRequest requestWith(
            String cardNumber,
            String expiryDate,
            String cvv,
            String cardholderName,
            BigDecimal amount,
            String currency,
            String terminalId
    ) {
        return new AuthorizationRequest(
                cardNumber,
                expiryDate,
                cvv,
                cardholderName,
                amount,
                currency,
                terminalId,
                "MERCHANT001",
                "IDEMPOTENCY001"
        );
    }


    @Test
    void validate_validVisaCard_returnsValidatedCardInfo() {
        ValidatedCardInfo result = service.validate(requestId, validRequest());

        assertNotNull(result);
        assertEquals("411111******1111", result.maskedPan());
        assertEquals("1111", result.lastFour());
        assertEquals(CardBrand.VISA, result.cardBrand());
    }

    @Test
    void validate_validMastercard_returnsMastercardBrand() {
        AuthorizationRequest request = requestWith(
                "5555555555554444",
                "12/30",
                "123",
                "John Doe",
                new BigDecimal("100.00"),
                "USD",
                "TERM001"
        );

        ValidatedCardInfo result = service.validate(requestId, request);

        assertEquals(CardBrand.MASTERCARD, result.cardBrand());
        assertEquals("4444", result.lastFour());
        assertEquals("555555******4444", result.maskedPan());
    }

    @Test
    void validate_unknownCardBrand_returnsUnknown() {
        // Valid Luhn number with an unsupported brand prefix
        AuthorizationRequest request = requestWith(
                "6011111111111117",
                "12/30",
                "123",
                "John Doe",
                new BigDecimal("100.00"),
                "USD",
                "TERM001"
        );

        ValidatedCardInfo result = service.validate(requestId, request);

        assertEquals(CardBrand.UNKNOWN, result.cardBrand());
    }

    // Amount validation
    @Test
    void validate_positiveAmount_acceptsRequest() {
        AuthorizationRequest request = requestWith(
                "4111111111111111", "12/30", "123",
                "John Doe", new BigDecimal("0.01"),
                "USD", "TERM001"
        );

        assertDoesNotThrow(() -> service.validate(requestId, request));
    }

    // Currency validation
    @Test
    void validate_supportedCurrencies_acceptsRequest() {
        for (String currency : new String[]{
                "USD", "TWD"
        }) {
            AuthorizationRequest request = requestWith(
                    "4111111111111111", "12/30", "123",
                    "John Doe", new BigDecimal("100.00"),
                    currency, "TERM001"
            );

            assertDoesNotThrow(
                    () -> service.validate(requestId, request),
                    "Currency should be supported: " + currency
            );
        }
    }

    @Test
    void validate_unsupportedCurrency_throwsInvalidTransaction() {
        AuthorizationRequest request = requestWith(
                "4111111111111111", "12/30", "123",
                "John Doe", new BigDecimal("100.00"),
                "CAD", "TERM001"
        );

        assertDeclined(
                requestId,
                request,
                AuthResponseCode.INVALID_TRANSACTION
        );
    }

    // Card number validation
    @Test
    void validate_invalidLuhnNumber_throwsInvalidCardNumber() {
        AuthorizationRequest request = requestWith(
                "4111111111111112", "12/30", "123",
                "John Doe", new BigDecimal("100.00"),
                "USD", "TERM001"
        );

        assertDeclined(
                requestId,
                request,
                AuthResponseCode.INVALID_CARD_NUMBER
        );
    }

    @Test
    void validate_cardNumberWithLetters_throwsInvalidCardNumber() {
        AuthorizationRequest request = requestWith(
                "411111111111111A", "12/30", "123",
                "John Doe", new BigDecimal("100.00"),
                "USD", "TERM001"
        );

        assertDeclined(
                requestId,
                request,
                AuthResponseCode.INVALID_CARD_NUMBER
        );
    }

    @Test
    void validate_cardNumberWithSpaces_throwsInvalidCardNumber() {
        AuthorizationRequest request = requestWith(
                "4111 1111 1111 1111", "12/30", "123",
                "John Doe", new BigDecimal("100.00"),
                "USD", "TERM001"
        );

        assertDeclined(
                requestId,
                request,
                AuthResponseCode.INVALID_CARD_NUMBER
        );
    }

    // Expiry date validation
    @Test
    void validate_validExpiryDate_acceptsRequest() {
        AuthorizationRequest request = requestWith(
                "4111111111111111", "12/30", "123",
                "John Doe", new BigDecimal("100.00"),
                "USD", "TERM001"
        );

        assertDoesNotThrow(() -> service.validate(requestId, request));
    }

    @Test
    void validate_expiredCard_throwsExpiredCard() {
        AuthorizationRequest request = requestWith(
                "4111111111111111", "01/20", "123",
                "John Doe", new BigDecimal("100.00"),
                "USD", "TERM001"
        );

        assertDeclined(requestId,
                request,
                AuthResponseCode.EXPIRED_CARD
        );
    }

    // CVV validation
    @Test
    void validate_validThreeDigitCvv_acceptsRequest() {
        AuthorizationRequest request = requestWith(
                "4111111111111111", "12/30", "123",
                "John Doe", new BigDecimal("100.00"),
                "USD", "TERM001"
        );

        assertDoesNotThrow(() -> service.validate(requestId, request));
    }

    @Test
    void validate_twoDigitCvv_throwsIncorrectCvv() {
        AuthorizationRequest request = requestWith(
                "4111111111111111", "12/30", "12",
                "John Doe", new BigDecimal("100.00"),
                "USD", "TERM001"
        );

        assertDeclined(requestId, request, AuthResponseCode.INCORRECT_CVV);
    }

    @Test
    void validate_fourDigitCvv_throwsIncorrectCvv() {
        AuthorizationRequest request = requestWith(
                "4111111111111111", "12/30", "1234",
                "John Doe", new BigDecimal("100.00"),
                "USD", "TERM001"
        );

        assertDeclined(requestId, request, AuthResponseCode.INCORRECT_CVV);
    }

    // PAN masking
    @Test
    void validate_panMasking_preservesFirstSixAndLastFourDigits() {
        ValidatedCardInfo result = service.validate(requestId, validRequest());

        assertEquals("411111******1111", result.maskedPan());
        assertFalse(result.maskedPan().contains("4111111111111111"));
    }

    @Test
    void validate_panMasking_preservesLastFourDigits() {
        ValidatedCardInfo result = service.validate(requestId, validRequest());

        assertEquals("1111", result.lastFour());
    }

    // Helper method
    private void assertDeclined(
            String requestId,
            AuthorizationRequest request,
            AuthResponseCode expectedCode
    ) {
        AuthorizationException exception =
                assertThrows(
                        AuthorizationException.class,
                        () -> service.validate(requestId, request)
                );

        assertEquals(expectedCode, exception.getResponseCode());
    }
}