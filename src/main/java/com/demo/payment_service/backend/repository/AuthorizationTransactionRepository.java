package com.demo.payment_service.backend.repository;

import com.demo.payment_service.backend.model.AuthorizationTransactionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface AuthorizationTransactionRepository extends JpaRepository<AuthorizationTransactionEntity, UUID> {

}