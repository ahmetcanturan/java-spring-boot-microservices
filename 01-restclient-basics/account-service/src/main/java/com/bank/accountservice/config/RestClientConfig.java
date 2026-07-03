package com.bank.accountservice.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

// ===========================================================================
// WHAT IS RestClient?
// ===========================================================================
// RestClient is Spring's MODERN way to make HTTP calls from one service to
// another (also called "synchronous" HTTP calls, meaning: we send a request
// and we WAIT for the response before moving on).
//
// It was added in Spring 6 / Spring Boot 3.2, and it is meant to REPLACE
// the older "RestTemplate" class. Why replace RestTemplate?
//   - RestTemplate has been in "maintenance mode" for years (no new features).
//   - RestClient has a nicer, more readable "fluent" API (you chain methods
//     together, like .get().uri(...).retrieve().body(...)).
//   - RestClient supports both a classic blocking style AND can be swapped
//     for reactive usage if needed later.
//
// In short: if you are writing NEW code in a modern Spring Boot app today,
// use RestClient instead of RestTemplate.
// ===========================================================================
@Configuration
public class RestClientConfig {

    // This creates ONE reusable RestClient bean that is pre-configured to
    // always talk to card-service. Spring will create this bean once and
    // inject it wherever it's needed (see CardServiceClient).
    @Bean
    public RestClient cardServiceRestClient() {
        return RestClient.builder()
                // baseUrl() means: "every request made with this RestClient
                // automatically starts with this address". So later, when we
                // call .uri("/api/cards/account/1"), the REAL request goes to
                // "http://localhost:8082/api/cards/account/1".
                //
                // NOTE: This URL is hardcoded here on purpose! This is the
                // simplest possible way two services can find each other.
                // Later modules (like the Eureka/service-discovery module)
                // will show a smarter way to find services without hardcoding
                // addresses.
                .baseUrl("http://localhost:8082")
                .build();
    }
}
