package com.demo.payment_service.common.constants;

import java.util.Arrays;

public enum MerchantCategoryCode {

    GROCERY_STORES("5411", "Grocery Stores"),
    RESTAURANTS("5812", "Restaurants"),
    GAS_STATIONS("5541", "Service Stations"),
    ELECTRONICS_STORES("5732", "Electronics Stores"),
    DEPARTMENT_STORES("5311", "Department Stores");

    private final String code;
    private final String description;

    MerchantCategoryCode(String code, String description) {
        this.code = code;
        this.description = description;
    }

    public static MerchantCategoryCode fromCode(String code) {
        return Arrays.stream(values())
                .filter(mcc -> mcc.getCode().equals(code))
                .findFirst()
                .orElseThrow(() ->
                        new IllegalArgumentException("Unknown MCC: " + code)
                );
    }

    public String getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }
}