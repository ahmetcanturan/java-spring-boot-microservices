package com.bank.apigateway.filter;

import com.bank.apigateway.security.JwtValidator;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.Optional;

// ---------------------------------------------------------------------
// WHY DOES AUTHENTICATION LIVE HERE, AT THE GATEWAY?
// ---------------------------------------------------------------------
// Every request to a protected backend service (like account-service)
// must pass through this gateway first - there is no other way in. That
// makes the gateway the perfect single choke point to enforce "do you
// have a valid login token?" ONCE, instead of every backend service
// re-writing (and possibly getting wrong, or forgetting to update) its
// own copy of that same check. This pattern is sometimes called
// "authenticate once at the edge, pass identity downstream as a trusted
// header" - see the bottom of this class for the "pass identity
// downstream" part.
//
// This is a CUSTOM GatewayFilterFactory - Spring Cloud Gateway ships
// several built-in ones (e.g. "StripPrefix", "AddRequestHeader"), and
// this class adds our OWN one, usable in application.yml exactly like a
// built-in filter, under the name "Authentication" (Spring Cloud Gateway
// strips the "GatewayFilterFactory" suffix off the class name to get the
// filter's usable name - see application.yml's routes section).
@Component
public class AuthenticationGatewayFilterFactory
        extends AbstractGatewayFilterFactory<AuthenticationGatewayFilterFactory.Config> {

    private final JwtValidator jwtValidator;

    public AuthenticationGatewayFilterFactory(JwtValidator jwtValidator) {
        // Config.class tells the parent class what settings object this
        // filter accepts from application.yml (see Config below - we do
        // not need any settings, so it's empty, but Gateway's plumbing
        // still expects SOME Config class).
        super(Config.class);
        this.jwtValidator = jwtValidator;
    }

    @Override
    public GatewayFilter apply(Config config) {
        // This lambda runs for EVERY request that matches a route which
        // uses this filter (see application.yml: the /api/accounts/**
        // route lists "- Authentication" under its filters).
        return (exchange, chain) -> {
            ServerHttpRequest request = exchange.getRequest();

            // Step 1: look for "Authorization: Bearer <token>".
            String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);

            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                // No token at all, or header doesn't look like a bearer
                // token. Reject immediately with 401 - account-service is
                // NEVER called in this case.
                return unauthorized(exchange, "Missing or malformed Authorization header");
            }

            // Strip the "Bearer " prefix (7 characters) to get the raw
            // token string.
            String token = authHeader.substring(7);

            // Step 2: validate the token's signature and expiry using the
            // SAME shared secret that auth-service used to sign it.
            Optional<String> username = jwtValidator.validateAndExtractUsername(token);

            if (username.isEmpty()) {
                // Signature didn't match, or token expired, or it was
                // malformed. Either way: reject with 401, do not forward.
                return unauthorized(exchange, "Invalid or expired token");
            }

            // Step 3: token is valid! Forward the request to
            // account-service, but ALSO add a new header carrying the
            // username we just proved, so account-service (or any other
            // downstream service) can know WHO is calling without having
            // to re-parse or re-validate the JWT itself. This is the
            // "pass identity downstream as a trusted header" half of the
            // pattern mentioned above - account-service simply trusts
            // this header because it can only be reached through this
            // gateway.
            ServerHttpRequest mutatedRequest = request.mutate()
                    .header("X-Authenticated-User", username.get())
                    .build();

            return chain.filter(exchange.mutate().request(mutatedRequest).build());
        };
    }

    // Writes a plain 401 Unauthorized response and stops the request from
    // going any further (we never call chain.filter(...) in this path, so
    // account-service never sees the request).
    private Mono<Void> unauthorized(org.springframework.web.server.ServerWebExchange exchange, String reason) {
        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
        exchange.getResponse().getHeaders().add(HttpHeaders.CONTENT_TYPE, "application/json");

        byte[] bytes = ("{\"error\": \"" + reason + "\"}").getBytes(java.nio.charset.StandardCharsets.UTF_8);
        org.springframework.core.io.buffer.DataBuffer buffer = exchange.getResponse().bufferFactory().wrap(bytes);
        return exchange.getResponse().writeWith(Mono.just(buffer));
    }

    // Empty settings class. This filter does not need any per-route
    // configuration from application.yml (unlike, say, a built-in filter
    // that takes a "name" or "size" argument) - but AbstractGatewayFilterFactory
    // still requires SOME Config class to be wired up.
    public static class Config {
    }
}
