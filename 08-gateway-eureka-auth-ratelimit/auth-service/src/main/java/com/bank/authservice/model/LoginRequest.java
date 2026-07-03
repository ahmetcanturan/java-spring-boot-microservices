package com.bank.authservice.model;

// The JSON body the client sends to POST /api/auth/login, e.g.:
//   { "username": "alice", "password": "password123" }
public record LoginRequest(String username, String password) {
}
