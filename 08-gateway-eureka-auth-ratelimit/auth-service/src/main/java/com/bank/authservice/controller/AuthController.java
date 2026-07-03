package com.bank.authservice.controller;

import com.bank.authservice.model.DemoUser;
import com.bank.authservice.model.LoginRequest;
import com.bank.authservice.model.LoginResponse;
import com.bank.authservice.security.DemoUserStore;
import com.bank.authservice.security.JwtIssuer;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

// POST /api/auth/login - the ONLY endpoint in this service.
//
// This is a PUBLIC route: anyone can call it without already having a
// token (that would be a chicken-and-egg problem - you need to log in
// BEFORE you have a token!). api-gateway's routing config for
// /api/auth/** does NOT attach the authentication filter, precisely so
// this endpoint stays reachable by anyone.
@RestController
public class AuthController {

    private final DemoUserStore demoUserStore;
    private final JwtIssuer jwtIssuer;

    public AuthController(DemoUserStore demoUserStore, JwtIssuer jwtIssuer) {
        this.demoUserStore = demoUserStore;
        this.jwtIssuer = jwtIssuer;
    }

    @PostMapping("/api/auth/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        DemoUser user = demoUserStore.authenticate(request.username(), request.password());

        if (user == null) {
            // Wrong username, wrong password, or user does not exist.
            // We deliberately do NOT say WHICH of those is wrong - saying
            // "wrong password" vs "unknown user" would leak information
            // about which usernames exist to an attacker guessing logins.
            return ResponseEntity.status(401).body(Map.of(
                    "error", "Invalid username or password"
            ));
        }

        // Credentials check passed - issue a signed JWT proving who this
        // user is, valid for a short time (see jwt.expiration-minutes in
        // application.yml). The client must now send this token back on
        // every future request, e.g.:
        //   Authorization: Bearer <token>
        String token = jwtIssuer.issueToken(user.username(), user.role());

        return ResponseEntity.ok(new LoginResponse(token, user.username(), user.role()));
    }
}
