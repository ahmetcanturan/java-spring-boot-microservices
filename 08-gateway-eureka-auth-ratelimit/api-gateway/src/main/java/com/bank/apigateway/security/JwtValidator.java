package com.bank.apigateway.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

// Validates JWTs that were issued by auth-service.
//
// This is the "other end" of com.bank.authservice.security.JwtIssuer.
// Both classes use the SAME shared secret (see jwt.secret in each
// service's application.yml) - that shared secret is what lets THIS
// service (which never talked to auth-service directly) confirm that a
// token really was issued by auth-service and has not been tampered
// with.
//
// Why does authentication happen HERE, at the gateway, instead of inside
// account-service? Because the gateway is the ONE place every request
// already has to pass through. Checking the token here means:
//   - account-service (and every OTHER backend service we might add
//     later) does not need to duplicate JWT-checking code.
//   - There's only ONE place to fix if we ever find a bug in our
//     token-checking logic, instead of N places.
//   - Backend services can be simpler and just trust the gateway already
//     did this check ("authenticate once at the edge, pass identity
//     downstream as a trusted header" - see AuthenticationGatewayFilterFactory).
@Component
public class JwtValidator {

    private final SecretKey signingKey;

    public JwtValidator(@Value("${jwt.secret}") String secret) {
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    // Result of validating a token: either a username (success) or empty
    // (invalid signature, expired, malformed, or missing).
    public Optional<String> validateAndExtractUsername(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(signingKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            // If parseSignedClaims(...) did not throw, the signature is
            // valid AND the token has not expired (jjwt checks the
            // "exp" claim automatically and throws ExpiredJwtException if
            // it's in the past - see the catch block below).
            return Optional.of(claims.getSubject());

        } catch (ExpiredJwtException e) {
            // Token signature is fine, but it's past its expiration time.
            // Expected to happen naturally (tokens expire after 15
            // minutes in this module) - not a bug, just means "log in
            // again".
            return Optional.empty();

        } catch (JwtException | IllegalArgumentException e) {
            // Covers: bad signature (someone tampered with the token, or
            // it was signed with a different secret), malformed token,
            // null/blank token, unsupported token, etc. Any of these
            // means "this is not a token we trust".
            return Optional.empty();
        }
    }
}
