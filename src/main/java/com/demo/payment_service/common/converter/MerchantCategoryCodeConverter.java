package com.demo.payment_service.common.converter;

import com.demo.payment_service.common.constants.MerchantCategoryCode;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class MerchantCategoryCodeConverter
        implements AttributeConverter<MerchantCategoryCode, String> {

    @Override
    public String convertToDatabaseColumn(MerchantCategoryCode mcc) {
        return mcc == null ? null : mcc.getCode();
    }

    @Override
    public MerchantCategoryCode convertToEntityAttribute(String code) {
        return code == null ? null : MerchantCategoryCode.fromCode(code);
    }
}
