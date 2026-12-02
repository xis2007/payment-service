package com.demo.payment_service.backend.repository;

import com.demo.payment_service.backend.model.AuthorizationRequestEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AuthorizationRequestRepository extends JpaRepository<AuthorizationRequestEntity, Long> {

}