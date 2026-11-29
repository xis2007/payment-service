package com.demo.payment_service.common.constants;

public enum AuthResponseCode {
    APPROVED("00", "Approved"),
    INVALID_MERCHANT("03", "Invalid merchant"),
    INVALID_AMOUNT("13", "Invalid amount"),
    INVALID_CARD_NUMBER("14", "Invalid card number"),
    FORMAT_ERROR("30", "Format error"),
    EXPIRED_CARD("54", "Expired card");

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
