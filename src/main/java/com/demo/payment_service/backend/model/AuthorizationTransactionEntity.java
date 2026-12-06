package com.demo.payment_service.backend.model;

import com.demo.payment_service.common.constants.AuthStatus;
import com.demo.payment_service.common.constants.TransactionStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "authorization_transactions")
public class AuthorizationTransactionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID transactionId;

    @Column(nullable = false, unique = true)
    private String requestId;

    @Column(nullable = false)
    private String correlationId;

    @Column(nullable = false)
    private String merchantId;

    @Column(nullable = false)
    private String terminalId;

    @Column(nullable = false)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(nullable = false, length = 19)
    private String maskedPan;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransactionStatus transactionStatus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AuthStatus authStatus;

    private String authorizationCode;

    private String responseCode;

    private String responseMessage;

    @Column(nullable = false)
    private Instant createdAt;

    private Instant updatedAt;
}
