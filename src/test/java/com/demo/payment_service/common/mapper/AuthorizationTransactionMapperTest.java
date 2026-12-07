package com.demo.payment_service.common.mapper;

import com.demo.payment_service.backend.model.AuthorizationTransactionEntity;
import com.demo.payment_service.common.constants.CardBrand;
import com.demo.payment_service.common.constants.Currency;
import com.demo.payment_service.common.constants.TransactionStatus;
import com.demo.payment_service.common.dto.AuthorizationRequest;
import com.demo.payment_service.common.dto.ValidatedCardInfo;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

class AuthorizationTransactionMapperTest {
    private final AuthorizationTransactionMapper mapper = new AuthorizationTransactionMapper();

    @Test
    void toEntity_shouldMapAllFieldsAndInitializeDefaultStatuses() {
        // Arrange
        AuthorizationRequest request = new AuthorizationRequest(
                "4111111111111234",
                "12/99",
                "123",
                "TEST HOLDER",
                new BigDecimal("29.00"),
                Currency.USD.toString(),
                "TERM-001",
                "MERCH-12345",
                "IDEM0001"
        );
        ValidatedCardInfo cardInfo = new ValidatedCardInfo("411111******1234", "1234", CardBrand.VISA);

        // Act
        AuthorizationTransactionEntity entity = mapper.toEntity("REQ-1", "CORR-1", request, cardInfo);

        // Assert
        assertThat(entity.getRequestId()).isEqualTo("REQ-1");
        assertThat(entity.getCorrelationId()).isEqualTo("CORR-1");
        assertThat(entity.getMerchantId()).isEqualTo("MERCH-12345");
        assertThat(entity.getTerminalId()).isEqualTo("TERM-001");
        assertThat(entity.getAmount()).isEqualByComparingTo("29.00");
        assertThat(entity.getCurrency()).isEqualTo("USD");
        assertThat(entity.getMaskedPan()).isEqualTo("411111******1234");
        assertThat(entity.getTransactionStatus()).isEqualTo(TransactionStatus.CREATED);
        assertThat(entity.getCreatedAt()).isNotNull();
    }
}