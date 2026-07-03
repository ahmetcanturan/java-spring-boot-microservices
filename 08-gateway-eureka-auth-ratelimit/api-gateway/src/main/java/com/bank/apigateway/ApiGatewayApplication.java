package com.bank.apigateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// Main entry point for api-gateway.
//
// Like account-service and auth-service, this app auto-registers with
// Eureka just by having "spring-cloud-starter-netflix-eureka-client" on
// the classpath. Registering the GATEWAY itself with Eureka is not
// strictly required for routing to work (the gateway only needs to be
// able to FETCH the registry, not be IN it), but it's harmless and means
// you can see "API-GATEWAY" listed in the Eureka dashboard too.
@SpringBootApplication
public class ApiGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }
}
