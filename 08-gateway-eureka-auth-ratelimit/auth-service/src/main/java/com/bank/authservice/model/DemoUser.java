package com.bank.authservice.model;

// A single hardcoded demo user: username, password (plain text - see the
// big warning in DemoUserStore), and their role/permission level.
//
// In a REAL system, passwords would never be stored in plain text like
// this - you would store a salted hash (e.g. using BCrypt) and compare
// hashes, and users would live in a real database, not a hardcoded list.
// We hardcode everything here on purpose, to keep this lesson focused on
// "how does the gateway use a JWT once auth-service issues one?" rather
// than "how do I build a full user-management system?".
public record DemoUser(String username, String password, String role) {
}
