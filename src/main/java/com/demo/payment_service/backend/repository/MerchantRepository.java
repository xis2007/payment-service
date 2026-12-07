package com.demo.payment_service.backend.repository;

import com.demo.payment_service.backend.model.MerchantEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MerchantRepository extends JpaRepository<MerchantEntity, String> {

}