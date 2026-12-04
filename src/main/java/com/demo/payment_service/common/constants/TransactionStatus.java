package com.demo.payment_service.common.constants;

public enum TransactionStatus {
    CREATED,
    SENT_TO_NETWORK,
    RESPONSE_RECEIVED,
    COMPLETED,
    FAILED,
    UNKNOWN
}
