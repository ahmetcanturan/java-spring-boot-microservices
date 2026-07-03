package com.bank.apigateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// Main entry point for api-gateway.
//
// Running this class starts an embedded Netty server on port 8080
// (see application.yml) with Spring Cloud Gateway wired up.
//
// WHAT IS AN API GATEWAY? (read this first if it's a new term for you)
// ----------------------------------------------------------------------
// Imagine a bank building with many departments (accounts department,
// cards department, loans department, and so on), each in a different
// room, each with its own door. If every single customer had to learn
// which exact room/door to walk into for every request, that would be
// confusing and fragile (rooms could move, get renumbered, etc).
//
// Instead, real banks have ONE reception desk / front door. You walk in,
// tell the receptionist what you need, and THEY send you to the right
// department. You (the customer) never need to know the internal layout.
//
// An API Gateway is exactly that "front desk" but for HTTP APIs:
//   - Clients (mobile apps, web frontends, other systems) only ever call
//     ONE address: this gateway (http://localhost:8080 in this module).
//   - The gateway looks at the incoming request's PATH and decides which
//     backend microservice should actually handle it.
//   - It then forwards ("proxies") the request there, waits for the
//     response, and sends that response back to the client - the client
//     never talks to account-service or card-service directly.
//
// WHY NOT LET CLIENTS CALL EACH MICROSERVICE DIRECTLY?
// ----------------------------------------------------------------------
// If clients called account-service and card-service directly, they
// would need to:
//   - Know every service's exact host + port (and update that if it moves).
//   - Handle CORS configuration separately for every single service.
//   - Duplicate authentication / authorization logic in every service
//     (or trust every service to implement it correctly and consistently).
//   - Duplicate cross-cutting concerns like rate limiting, logging, and
//     response header conventions in every single service.
// A gateway centralizes ALL of that in one place, so each backend service
// (account-service, card-service, ...) can stay simple and just focus on
// its own business logic.
//
// WHAT THIS MODULE DOES vs WHAT MODULE 08 ADDS
// ----------------------------------------------------------------------
// This module (07) uses STATIC routes: we hardcode
// "account-service lives at http://localhost:8093" directly in
// application.yml. That works, but it's fragile - if account-service's
// port or host ever changes, we would have to manually edit this gateway's
// configuration and restart it.
//
// Module 08 (gateway-eureka-auth-ratelimit) upgrades this SAME idea so the
// gateway instead asks Eureka (a "service registry") "where is
// account-service right now?" at request time, and ALSO adds real
// authentication and rate limiting filters. This module intentionally
// keeps things simple first so you understand routes and filters before
// adding service discovery, auth, and rate limiting on top.
@SpringBootApplication
public class ApiGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }
}
