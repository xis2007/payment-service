package com.demo.payment_service.backend.service;

import static org.junit.jupiter.api.Assertions.*;

import com.demo.payment_service.backend.exception.AuthorizationException;
import com.demo.payment_service.common.constants.AuthResponseCode;
import com.demo.payment_service.common.constants.CardBrand;
import com.demo.payment_service.common.dto.PaymentRequest;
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

    private PaymentRequest validRequest() {
        return new PaymentRequest(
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

    private PaymentRequest requestWith(
            String cardNumber,
            String expiryDate,
            String cvv,
            String cardholderName,
            BigDecimal amount,
            String currency,
            String terminalId
    ) {
        return new PaymentRequest(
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
        PaymentRequest request = requestWith(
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
        PaymentRequest request = requestWith(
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

    // Required metadata validation
    @Test
    void validate_nullTerminalId_throwsFormatError() {
        PaymentRequest request = requestWith(
                "4111111111111111", "12/30", "123",
                "John Doe", new BigDecimal("100.00"),
                "USD", null
        );

        assertDeclined(requestId, request, AuthResponseCode.FORMAT_ERROR);
    }

    @Test
    void validate_blankTerminalId_throwsFormatError() {
        PaymentRequest request = requestWith(
                "4111111111111111", "12/30", "123",
                "John Doe", new BigDecimal("100.00"),
                "USD", " "
        );

        assertDeclined(requestId, request, AuthResponseCode.FORMAT_ERROR);
    }

    @Test
    void validate_blankCardholderName_throwsFormatError() {
        PaymentRequest request = requestWith(
                "4111111111111111", "12/30", "123",
                " ", new BigDecimal("100.00"),
                "USD", "TERM001"
        );

        assertDeclined(requestId, request, AuthResponseCode.FORMAT_ERROR);
    }

    // Amount validation
    @Test
    void validate_nullAmount_throwsInvalidAmount() {
        PaymentRequest request = requestWith(
                "4111111111111111", "12/30", "123",
                "John Doe", null, "USD", "TERM001"
        );

        assertDeclined(requestId, request, AuthResponseCode.INVALID_AMOUNT);
    }

    @Test
    void validate_zeroAmount_throwsInvalidAmount() {
        PaymentRequest request = requestWith(
                "4111111111111111", "12/30", "123",
                "John Doe", BigDecimal.ZERO, "USD", "TERM001"
        );

        assertDeclined(requestId, request, AuthResponseCode.INVALID_AMOUNT);
    }

    @Test
    void validate_negativeAmount_throwsInvalidAmount() {
        PaymentRequest request = requestWith(
                "4111111111111111", "12/30", "123",
                "John Doe", new BigDecimal("-10.00"),
                "USD", "TERM001"
        );

        assertDeclined(requestId, request, AuthResponseCode.INVALID_AMOUNT);
    }

    @Test
    void validate_positiveAmount_acceptsRequest() {
        PaymentRequest request = requestWith(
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
                "USD", "TWD", "EUR", "JPY", "GBP"
        }) {
            PaymentRequest request = requestWith(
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
    void validate_lowercaseCurrency_acceptsRequest() {
        PaymentRequest request = requestWith(
                "4111111111111111", "12/30", "123",
                "John Doe", new BigDecimal("100.00"),
                "usd", "TERM001"
        );

        assertDoesNotThrow(() -> service.validate(requestId, request));
    }

    @Test
    void validate_unsupportedCurrency_throwsInvalidTransaction() {
        PaymentRequest request = requestWith(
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

    @Test
    void validate_blankCurrency_throwsInvalidTransaction() {
        PaymentRequest request = requestWith(
                "4111111111111111", "12/30", "123",
                "John Doe", new BigDecimal("100.00"),
                " ", "TERM001"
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
        PaymentRequest request = requestWith(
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
        PaymentRequest request = requestWith(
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
        PaymentRequest request = requestWith(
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

    @Test
    void validate_nullCardNumber_throwsInvalidCardNumber() {
        PaymentRequest request = requestWith(
                null, "12/30", "123",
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
    void validate_cardNumberTooShort_throwsInvalidCardNumber() {
        PaymentRequest request = requestWith(
                "4111111111111", "12/30", "123",
                "John Doe", new BigDecimal("100.00"),
                "USD", "TERM001"
        );

        assertDeclined(requestId,
                request,
                AuthResponseCode.INVALID_CARD_NUMBER
        );
    }

    @Test
    void validate_cardNumberTooLong_throwsInvalidCardNumber() {
        PaymentRequest request = requestWith(
                "41111111111111111111", "12/30", "123",
                "John Doe", new BigDecimal("100.00"),
                "USD", "TERM001"
        );

        assertDeclined(requestId,
                request,
                AuthResponseCode.INVALID_CARD_NUMBER
        );
    }

    // Expiry date validation
    @Test
    void validate_validExpiryDate_acceptsRequest() {
        PaymentRequest request = requestWith(
                "4111111111111111", "12/30", "123",
                "John Doe", new BigDecimal("100.00"),
                "USD", "TERM001"
        );

        assertDoesNotThrow(() -> service.validate(requestId, request));
    }

    @Test
    void validate_expiredCard_throwsExpiredCard() {
        PaymentRequest request = requestWith(
                "4111111111111111", "01/20", "123",
                "John Doe", new BigDecimal("100.00"),
                "USD", "TERM001"
        );

        assertDeclined(requestId,
                request,
                AuthResponseCode.EXPIRED_CARD
        );
    }

    @Test
    void validate_invalidExpiryMonth_throwsFormatError() {
        PaymentRequest request = requestWith(
                "4111111111111111", "13/30", "123",
                "John Doe", new BigDecimal("100.00"),
                "USD", "TERM001"
        );

        assertDeclined(requestId, request, AuthResponseCode.FORMAT_ERROR);
    }

    @Test
    void validate_invalidExpiryFormat_throwsFormatError() {
        PaymentRequest request = requestWith(
                "4111111111111111", "2030-12", "123",
                "John Doe", new BigDecimal("100.00"),
                "USD", "TERM001"
        );

        assertDeclined(requestId, request, AuthResponseCode.FORMAT_ERROR);
    }

    @Test
    void validate_blankExpiryDate_throwsFormatError() {
        PaymentRequest request = requestWith(
                "4111111111111111", " ", "123",
                "John Doe", new BigDecimal("100.00"),
                "USD", "TERM001"
        );

        assertDeclined(requestId, request, AuthResponseCode.FORMAT_ERROR);
    }

    @Test
    void validate_nullExpiryDate_throwsFormatError() {
        PaymentRequest request = requestWith(
                "4111111111111111", null, "123",
                "John Doe", new BigDecimal("100.00"),
                "USD", "TERM001"
        );

        assertDeclined(requestId, request, AuthResponseCode.FORMAT_ERROR);
    }

    // CVV validation
    @Test
    void validate_validThreeDigitCvv_acceptsRequest() {
        PaymentRequest request = requestWith(
                "4111111111111111", "12/30", "123",
                "John Doe", new BigDecimal("100.00"),
                "USD", "TERM001"
        );

        assertDoesNotThrow(() -> service.validate(requestId, request));
    }

    @Test
    void validate_zeroDigitCvv_throwsIncorrectCvv() {
        PaymentRequest request = requestWith(
                "4111111111111111", "12/30", "",
                "John Doe", new BigDecimal("100.00"),
                "USD", "TERM001"
        );

        assertDeclined(requestId, request, AuthResponseCode.INCORRECT_CVV);
    }

    @Test
    void validate_nullCvv_throwsIncorrectCvv() {
        PaymentRequest request = requestWith(
                "4111111111111111", "12/30", null,
                "John Doe", new BigDecimal("100.00"),
                "USD", "TERM001"
        );

        assertDeclined(requestId, request, AuthResponseCode.INCORRECT_CVV);
    }

    @Test
    void validate_twoDigitCvv_throwsIncorrectCvv() {
        PaymentRequest request = requestWith(
                "4111111111111111", "12/30", "12",
                "John Doe", new BigDecimal("100.00"),
                "USD", "TERM001"
        );

        assertDeclined(requestId, request, AuthResponseCode.INCORRECT_CVV);
    }

    @Test
    void validate_fourDigitCvv_throwsIncorrectCvv() {
        PaymentRequest request = requestWith(
                "4111111111111111", "12/30", "1234",
                "John Doe", new BigDecimal("100.00"),
                "USD", "TERM001"
        );

        assertDeclined(requestId, request, AuthResponseCode.INCORRECT_CVV);
    }

    @Test
    void validate_alphanumericCvv_throwsIncorrectCvv() {
        PaymentRequest request = requestWith(
                "4111111111111111", "12/30", "12A",
                "John Doe", new BigDecimal("100.00"),
                "USD", "TERM001"
        );

        assertDeclined(requestId, request, AuthResponseCode.INCORRECT_CVV);
    }

    @Test
    void validate_cvvWithWhitespace_throwsIncorrectCvv() {
        PaymentRequest request = requestWith(
                "4111111111111111", "12/30", " 12",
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
            PaymentRequest request,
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