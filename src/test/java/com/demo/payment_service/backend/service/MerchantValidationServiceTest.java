package com.demo.payment_service.backend.service;

import static org.junit.jupiter.api.Assertions.*;

import com.demo.payment_service.backend.exception.AuthorizationException;
import com.demo.payment_service.backend.model.MerchantEntity;
import com.demo.payment_service.backend.repository.MerchantRepository;
import com.demo.payment_service.common.constants.AuthResponseCode;
import com.demo.payment_service.common.constants.Currency;
import com.demo.payment_service.common.constants.MerchantCategoryCode;
import com.demo.payment_service.common.constants.MerchantStatus;
import com.demo.payment_service.common.dto.AuthorizationRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.Optional;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MerchantValidationServiceTest {

    private MerchantValidationService validationService;

    @Mock
    private MerchantRepository merchantRepo;

    @Mock
    private AuthorizationRequest request;

    private static final String REQUEST_ID = "req-12345";
    private static final String MERCHANT_ID = "MER000001";

    @BeforeEach
    void setUp() {
        validationService = new MerchantValidationService(merchantRepo);
    }

    @Test
    void validate_WhenMerchantExists_ReturnsMerchantEntity() {
        // Arrange
        MerchantEntity expectedMerchant = MerchantEntity.builder()
                .merchantId(MERCHANT_ID)
                .merchantName("Test Merchant")
                .status(MerchantStatus.ACTIVE)
                .mcc(MerchantCategoryCode.RESTAURANTS)
                .currency(Currency.USD)
                .build();
        when(request.merchantId()).thenReturn(MERCHANT_ID);
        when(merchantRepo.findById(MERCHANT_ID)).thenReturn(Optional.of(expectedMerchant));

        // Act
        MerchantEntity actualMerchant = validationService.validate(REQUEST_ID, request);

        // Assert
        assertNotNull(actualMerchant);
        assertSame(expectedMerchant, actualMerchant);
        verify(merchantRepo).findById(MERCHANT_ID);
    }

    @Test
    void validate_WhenMerchantIdIsNullOrBlank_ThrowsBadRequestException() {
        String[] invalidIds = {null, "", "   "};

        for (String invalidMerchantId : invalidIds) {
            when(request.merchantId()).thenReturn(invalidMerchantId);

            AuthorizationException ex = assertThrows(
                    AuthorizationException.class,
                    () -> validationService.validate(REQUEST_ID, request)
            );

            assertEquals(HttpStatus.BAD_REQUEST, ex.getHttpStatus());
            assertEquals(AuthResponseCode.FORMAT_ERROR, ex.getResponseCode());
            assertEquals(REQUEST_ID, ex.getRequestId());
            assertEquals("Missing terminal ID or cardholder name", ex.getMessage());
        }
    }

    @Test
    void validate_WhenMerchantNotFound_ThrowsNotFoundException() {
        // Arrange
        when(request.merchantId()).thenReturn(MERCHANT_ID);
        when(merchantRepo.findById(MERCHANT_ID)).thenReturn(Optional.empty());

        // Act & Assert
        AuthorizationException ex = assertThrows(
                AuthorizationException.class,
                () -> validationService.validate(REQUEST_ID, request)
        );

        // Verify exception details
        assertEquals(HttpStatus.NOT_FOUND, ex.getHttpStatus());
        assertEquals(AuthResponseCode.INVALID_MERCHANT, ex.getResponseCode());
        assertEquals(REQUEST_ID, ex.getRequestId());
        assertEquals("Merchant not found", ex.getMessage());

        verify(merchantRepo).findById(MERCHANT_ID);
    }
}
