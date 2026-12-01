package com.demo.payment_service.common.constants;

public enum AuthResponseCode {
    // 1. Approval
    APPROVED("00", "Approved"),

    // 2. Structural, Merchant & Terminal Validation (Gateway / Acquirer)
    INVALID_MERCHANT("03", "Invalid merchant"),
    INVALID_TRANSACTION("12", "Invalid transaction"),
    INVALID_AMOUNT("13", "Invalid amount"),
    INVALID_CARD_NUMBER("14", "Invalid card number"),
    FORMAT_ERROR("30", "Format error"),
    TERMINAL_NOT_PERMITTED("58", "Transaction not permitted to terminal"),

    // 3. Card State & Security Checks
    EXPIRED_CARD("54", "Expired card"),
    INCORRECT_PIN("55", "Incorrect PIN"),
    CARD_NOT_PERMITTED("57", "Transaction not permitted to cardholder"),
    INCORRECT_CVV("82", "Negative CAM, dCVV, iCVV, or CVV results"),

    // 4. Risk, Fraud & Velocity Checks
    PICK_UP_CARD("04", "Pick up card (no fraud)"),
    PICK_UP_CARD_FRAUD("07", "Pick up card, special condition (fraud)"),
    LOST_CARD("41", "Lost card, pick up"),
    STOLEN_CARD("43", "Stolen card, pick up"),
    SUSPECTED_FRAUD("59", "Suspected fraud"),
    EXCEEDS_WITHDRAWAL_LIMIT("61", "Exceeds withdrawal amount limit"),
    RESTRICTED_CARD("62", "Restricted card"),
    SECURITY_VIOLATION("63", "Security violation"),
    EXCEEDS_FREQUENCY_LIMIT("65", "Exceeds withdrawal frequency limit"),

    // 5. Issuer / Account Balance Decisions
    DO_NOT_HONOR("05", "Do not honor"),
    INSUFFICIENT_FUNDS("51", "Insufficient funds"),

    // 6. Network, Routing & System Errors
    NO_SUCH_ISSUER("15", "No such issuer"),
    DUPLICATE_TRANSMISSION("94", "Duplicate transmission"),
    ISSUER_INOPERATIVE("91", "Issuer or switch is inoperative"),
    SYSTEM_MALFUNCTION("96", "System malfunction");

    private final String code;
    private final String defaultMessage;

    AuthResponseCode(String code, String defaultMessage) {
        this.code = code;
        this.defaultMessage = defaultMessage;
    }

    public String getCode() {
        return code;
    }

    public String getDefaultMessage() {
        return defaultMessage;
    }
}
