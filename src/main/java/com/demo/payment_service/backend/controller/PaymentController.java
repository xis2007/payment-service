package com.demo.payment_service.backend.controller;

import com.demo.payment_service.backend.service.PaymentService;
import com.demo.payment_service.common.dto.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {
    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/authorization")
    public ResponseEntity<ApiResponse> processPayment(@RequestBody String encryptedPayload) {
        return paymentService.authorize(encryptedPayload);
    }
}