package com.demo.payment_service.backend.client.network;

import com.demo.payment_service.backend.exception.AuthorizationException;
import com.demo.payment_service.common.constants.AuthResponseCode;
import com.demo.payment_service.common.dto.NetworkAuthorizationRequest;
import com.demo.payment_service.common.dto.NetworkAuthorizationResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;

@Service
public class CardNetworkGateway {
    private final CardNetworkClient cardNetworkClient;

    public CardNetworkGateway(CardNetworkClient cardNetworkClient) {
        this.cardNetworkClient = cardNetworkClient;
    }

    public NetworkAuthorizationResponse authorize(NetworkAuthorizationRequest request) {
        try {
            return cardNetworkClient.authorize(request);

        } catch (ResourceAccessException ex) {
            // Connection refused, DNS failure, or read/connect timeout
            throw new AuthorizationException(
                    HttpStatus.GATEWAY_TIMEOUT,
                    AuthResponseCode.ISSUER_INOPERATIVE,
                    request.requestId(),
                    AuthResponseCode.ISSUER_INOPERATIVE.getDefaultMessage()
            );

        } catch (RestClientException ex) {
            // JSON deserialization error or unexpected client failure
            throw new AuthorizationException(
                    HttpStatus.BAD_GATEWAY,
                    AuthResponseCode.SYSTEM_MALFUNCTION,
                    request.requestId(),
                    AuthResponseCode.SYSTEM_MALFUNCTION.getDefaultMessage()
            );
        }
    }
}