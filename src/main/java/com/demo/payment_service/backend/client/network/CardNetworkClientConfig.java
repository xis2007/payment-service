package com.demo.payment_service.backend.client.network;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

@Configuration
public class CardNetworkClientConfig {

    @Bean
    public CardNetworkClient cardNetworkClient(@Value("${card-network.base-url}") String baseUrl) {
        RestClient restClient = RestClient
                .builder()
                .baseUrl(baseUrl)
                .build();

        HttpServiceProxyFactory factory = HttpServiceProxyFactory
                .builderFor(RestClientAdapter.create(restClient))
                .build();

        return factory.createClient(CardNetworkClient.class);
    }
}
