package com.demo.payment_service.backend.model;

import com.demo.payment_service.common.constants.Currency;
import com.demo.payment_service.common.constants.MerchantCategoryCode;
import com.demo.payment_service.common.constants.MerchantStatus;
import com.demo.payment_service.common.converter.MerchantCategoryCodeConverter;
import jakarta.persistence.*;

@Entity
@Table(name = "merchants")
public class MerchantEntity {

    @Id
    @Column(name = "merchant_id")
    private String merchantId;

    @Column(name = "merchant_name", nullable = false)
    private String merchantName;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private MerchantStatus merchantStatus;

    /**
     *  Merchant Category Code
     */
    @Convert(converter = MerchantCategoryCodeConverter.class)
    @Column(name = "mcc", length = 4)
    private MerchantCategoryCode mcc;

    @Enumerated(EnumType.STRING)
    @Column(name = "currency", length = 3)
    private Currency currency;

    protected MerchantEntity() {

    }

    private MerchantEntity(Builder builder) {
        this.merchantId = builder.merchantId;
        this.merchantName = builder.merchantName;
        this.merchantStatus = builder.status;
        this.mcc = builder.mcc;
        this.currency = builder.currency;
    }

    public static Builder builder() {
        return new Builder();
    }

    public String getMerchantId() {
        return merchantId;
    }

    public String getMerchantName() {
        return merchantName;
    }

    public MerchantStatus getMerchantStatus() {
        return merchantStatus;
    }

    public MerchantCategoryCode getMcc() {
        return mcc;
    }

    public Currency getCurrency() {
        return currency;
    }

    public boolean isActive() {
        return MerchantStatus.ACTIVE.equals(merchantStatus);
    }

    public static class Builder {
        private String merchantId;
        private String merchantName;
        private MerchantStatus status;
        private MerchantCategoryCode mcc;
        private Currency currency;

        private Builder() {
        }

        public Builder merchantId(String merchantId) {
            this.merchantId = merchantId;
            return this;
        }

        public Builder merchantName(String merchantName) {
            this.merchantName = merchantName;
            return this;
        }

        public Builder status(MerchantStatus status) {
            this.status = status;
            return this;
        }

        public Builder mcc(MerchantCategoryCode mcc) {
            this.mcc = mcc;
            return this;
        }

        public Builder currency(Currency currency) {
            this.currency = currency;
            return this;
        }

        public MerchantEntity build() {
            return new MerchantEntity(this);
        }
    }
}
