package com.demo.payment_service.backend.controller;

import com.demo.payment_service.backend.service.PaymentService;
import com.demo.payment_service.common.dto.PaymentRequest;
import com.demo.payment_service.common.dto.PaymentResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {
    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/authorization")
    public PaymentResponse processPayment(@RequestBody PaymentRequest request) {
        return paymentService.authorize(request);
    }
}