CREATE TABLE authorization_transactions (
    transaction_id UUID PRIMARY KEY,
    request_id VARCHAR(255) NOT NULL UNIQUE,
    correlation_id VARCHAR(255) NOT NULL,
    merchant_id VARCHAR(255) NOT NULL,
    terminal_id VARCHAR(255) NOT NULL,
    amount NUMERIC(19, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    masked_pan VARCHAR(4) NOT NULL,
    transaction_status VARCHAR(50) NOT NULL,
    auth_status VARCHAR(50) NOT NULL,
    authorization_code VARCHAR(255),
    response_code VARCHAR(255),
    response_message VARCHAR(255),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE
);