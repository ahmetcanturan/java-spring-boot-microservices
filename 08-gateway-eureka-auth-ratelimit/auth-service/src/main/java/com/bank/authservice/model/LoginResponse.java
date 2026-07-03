package com.bank.authservice.model;

// The JSON body returned on a SUCCESSFUL login, e.g.:
//   { "token": "eyJhbGciOi...", "username": "alice", "role": "CUSTOMER" }
//
// The "token" field is the JWT. From here on, the client must send this
// exact string back on every future request, in an HTTP header like:
//   Authorization: Bearer eyJhbGciOi...
public record LoginResponse(String token, String username, String role) {
}
