package com.demo.payment_service.backend.client.network;

import com.demo.payment_service.common.dto.NetworkAuthorizationRequest;
import com.demo.payment_service.common.dto.NetworkAuthorizationResponse;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;

@HttpExchange("/api/v1/network")
public interface CardNetworkClient {

    @PostExchange("/authorize")
    NetworkAuthorizationResponse authorize(@RequestBody NetworkAuthorizationRequest request);
}