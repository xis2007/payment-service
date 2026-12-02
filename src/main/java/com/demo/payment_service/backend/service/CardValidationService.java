package com.demo.payment_service.backend.service;

import com.demo.payment_service.backend.exception.AuthorizationException;
import com.demo.payment_service.common.constants.AuthResponseCode;
import com.demo.payment_service.common.constants.CardBrand;
import com.demo.payment_service.common.dto.AuthorizationRequest;
import com.demo.payment_service.common.dto.ValidatedCardInfo;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Set;

/**
 * Service responsible for performing synchronous, pre-authorization validation on incoming
 * PaymentRequest payloads.
 * <p>
 * The validation pipeline executes fail-fast checks in the following order:
 * Required terminal ID and cardholder name presence
 * Transaction amount positivity and supported ISO-4217 currency verification
 * Primary Account Number (PAN) digit length (13–19 digits) and Mod-10 Luhn checksum
 * Card expiration date format MM/YY and UTC expiration status
 * Optional 3-digit CVV format verification
 * <p>
 * Upon passing all checks, this service identifies the CardBrand and returns a
 * PCI-DSS-safe ValidatedCardInfo containing a masked PAN for downstream processing.
 */
@Service
public class CardValidationService {
    private static final DateTimeFormatter EXPIRY_FORMATTER = DateTimeFormatter.ofPattern("MM/yy");
    private static final Set<String> SUPPORTED_CURRENCIES = Set.of("USD", "TWD", "EUR", "JPY", "GBP");

    private final Clock clock;

    public CardValidationService() {
        this.clock = Clock.systemUTC();
    }

    /**
     * Validates the payment request parameters, card number integrity, expiration date, and CVV,
     * returning masked card details suitable for downstream authorization steps.
     *
     * @param request the incoming PaymentRequest containing transaction and card details;
     *                must not be null
     * @return a ValidatedCardInfo containing the masked PAN, last four digits, and detected CardBrand
     * @throws AuthorizationException if any validation check fails, carrying a specific AuthResponseCode
     */
    public ValidatedCardInfo validate(String requestId, AuthorizationRequest request) {
        // 1. Required Terminal & Cardholder Metadata
        if (isBlank(request.terminalId()) || isBlank(request.cardholderName())) {
            throw new AuthorizationException(
                    HttpStatus.BAD_REQUEST,
                    AuthResponseCode.FORMAT_ERROR,
                    requestId,
                    "Missing terminal ID or cardholder name"
            );
        }

        // 2. Amount & Currency Validation
        if (request.amount() == null || request.amount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new AuthorizationException(
                    HttpStatus.BAD_REQUEST,
                    AuthResponseCode.INVALID_AMOUNT,
                    requestId,
                    "Transaction amount must be greater than zero"
            );
        }
        if (isBlank(request.currency()) || !SUPPORTED_CURRENCIES.contains(request.currency().toUpperCase())) {
            throw new AuthorizationException(
                    HttpStatus.BAD_REQUEST,
                    AuthResponseCode.INVALID_TRANSACTION,
                    requestId,
                    "Unsupported or invalid currency"
            );
        }

        // 3. Card Number Format & Luhn Check
        String pan = request.cardNumber();
        if (isBlank(pan) || !pan.matches("\\d{13,19}") || !passesLuhnCheck(pan)) {
            throw new AuthorizationException(
                    HttpStatus.BAD_REQUEST,
                    AuthResponseCode.INVALID_CARD_NUMBER,
                    requestId,
                    "Card number failed format or Luhn validation"
            );
        }

        // 4. Expiry Date Format & Expiration Check
        validateExpiryDate(requestId, request.expiryDate());

        // 5. CVV Format Check (Assume no magnetic stripe swipes)
        CardBrand brand = detectCardBrand(pan);
        if (isBlank(request.cvv()) || !request.cvv().matches("\\d{" + 3 + "}")) {
            throw new AuthorizationException(
                    HttpStatus.BAD_REQUEST,
                    AuthResponseCode.INCORRECT_CVV,
                    requestId,
                    "Invalid CVV format"
            );
        }

        // 6. Return PCI-safe masked card context for downstream steps
        return new ValidatedCardInfo(
                maskPan(pan),
                pan.substring(pan.length() - 4),
                brand
        );
    }

    /**
     * Validates that the expiration date conforms to MM/YY format and has not expired
     * relative to the current UTC year and month. Cards remain valid through the final day of
     * their expiration month.
     *
     * @param expiryDate the card expiration date string in {@code MM/yy} format
     * @throws AuthorizationException with FORMAT_ERROR if blank or malformed, or if the expiration month has passed
     */
    private void validateExpiryDate(String requestId, String expiryDate) {
        if (isBlank(expiryDate) || !expiryDate.matches("(0[1-9]|1[0-2])/\\d{2}")) {
            throw new AuthorizationException(
                    HttpStatus.BAD_REQUEST,
                    AuthResponseCode.FORMAT_ERROR,
                    requestId,
                    "Expiry date must be in MM/YY format"
            );
        }

        try {
            YearMonth cardExpiry = YearMonth.parse(expiryDate, EXPIRY_FORMATTER);
            YearMonth currentMonth = YearMonth.now(clock);

            // Cards remain valid through the last day of their expiration month
            if (cardExpiry.isBefore(currentMonth)) {
                throw new AuthorizationException(
                        HttpStatus.BAD_REQUEST,
                        AuthResponseCode.EXPIRED_CARD,
                        requestId,
                        "Card is expired"
                );
            }
        } catch (DateTimeParseException e) {
            throw new AuthorizationException(
                    HttpStatus.BAD_REQUEST,
                    AuthResponseCode.FORMAT_ERROR,
                    requestId,
                    "Invalid expiry date"
            );
        }
    }

    /**
     * Verifies whether the given numeric Primary Account Number (PAN) satisfies the
     * Mod-10 Luhn checksum algorithm.
     *
     * @param pan a string consisting strictly of numeric digits
     * @return true if the Luhn checksum is divisible by 10; false otherwise
     */
    private boolean passesLuhnCheck(String pan) {
        int sum = 0;
        boolean alternate = false;
        for (int i = pan.length() - 1; i >= 0; i--) {
            int digit = pan.charAt(i) - '0';
            if (alternate) {
                digit *= 2;
                if (digit > 9) {
                    digit -= 9;
                }
            }
            sum += digit;
            alternate = !alternate;
        }
        return (sum % 10 == 0);
    }

    /**
     * Determines the card network brand based on Bank Identification Number (BIN) prefix rules.
     * For the purpose of this project, it only supports Visa and Mastercard.
     *
     * @param pan the validated numeric card number
     * @return VISA for 4 prefixes, MASTERCARD} for 51–55 and 2221–2720 prefixes, or UNKNOWN otherwise
     */
    private CardBrand detectCardBrand(String pan) {
        if (pan.startsWith("4")) {
            return CardBrand.VISA;
        }
        if (pan.matches("^5[1-5].*")
                || pan.matches("^2(2[2-9][1-9]|2[3-9]\\d|[3-6]\\d{2}|7([01]\\d|20)).*")) {
            return CardBrand.MASTERCARD;
        }
        return CardBrand.UNKNOWN;
    }

    /**
     * Masks the middle digits of a PAN with asterisks, preserving the first 6 digits (BIN) and last 4 digits
     * in accordance with PCI-DSS display standards.
     *
     * @param pan the full numeric card number (expected length between 13 and 19)
     * @return the masked PAN string (e.g., 411111******1111)
     */
    private String maskPan(String pan) {
        int visiblePrefix = 6;
        int visibleSuffix = 4;
        int maskedLength = pan.length() - visiblePrefix - visibleSuffix;
        return pan.substring(0, visiblePrefix)
                + "*".repeat(Math.max(0, maskedLength))
                + pan.substring(pan.length() - visibleSuffix);
    }

    /**
     * Checks whether a string is null, empty, or contains only whitespace characters.
     *
     * @param value the string to inspect
     * @return true if the string is null or blank; false otherwise
     */
    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}

