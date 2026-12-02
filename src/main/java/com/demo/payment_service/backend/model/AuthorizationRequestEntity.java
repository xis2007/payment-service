package com.demo.payment_service.backend.model;

import jakarta.persistence.*;

@Entity
@Table(name = "authorization_request")
public class AuthorizationRequestEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "request_id", nullable = false, unique = true, length = 64)
    private String requestId;

    @Column(name = "correlation_id", nullable = false, length = 64)
    private String correlationId;

    @Column(name = "encrypted_payload", nullable = false, columnDefinition = "TEXT")
    private String encryptedPayload;

    protected AuthorizationRequestEntity() {
    }

    private AuthorizationRequestEntity(Builder builder) {
        this.requestId = builder.authorizationId;
        this.correlationId = builder.correlationId;
        this.encryptedPayload = builder.encryptedPayload;
    }

    public static Builder builder() {
        return new Builder();
    }

    public Long getId() {
        return id;
    }

    public String getRequestId() {
        return requestId;
    }

    public void setRequestId(String authorizationId) {
        this.requestId = authorizationId;
    }

    public String getCorrelationId() {
        return correlationId;
    }

    public void setCorrelationId(String correlationId) {
        this.correlationId = correlationId;
    }

    public String getEncryptedPayload() {
        return encryptedPayload;
    }

    public void setEncryptedPayload(String encryptedPayload) {
        this.encryptedPayload = encryptedPayload;
    }

    public static class Builder {
        private String authorizationId;
        private String correlationId;
        private String encryptedPayload;

        private Builder() {
        }

        public Builder requestId(String authorizationId) {
            this.authorizationId = authorizationId;
            return this;
        }

        public Builder correlationId(String correlationId) {
            this.correlationId = correlationId;
            return this;
        }

        public Builder encryptedPayload(String encryptedPayload) {
            this.encryptedPayload = encryptedPayload;
            return this;
        }

        public AuthorizationRequestEntity build() {
            return new AuthorizationRequestEntity(this);
        }
    }
}
