package com.demo.payment_service.common.dto;

import com.demo.payment_service.common.constants.CardBrand;

public record ValidatedCardInfo(
    String maskedPan,
    String lastFour,
    CardBrand cardBrand
) {}
