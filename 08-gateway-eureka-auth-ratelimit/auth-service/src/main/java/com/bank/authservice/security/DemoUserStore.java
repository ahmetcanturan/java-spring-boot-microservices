package com.bank.authservice.security;

import com.bank.authservice.model.DemoUser;
import org.springframework.stereotype.Component;

import java.util.Map;

// A tiny, hardcoded, in-memory "user database" for this learning module.
//
// *** THIS IS NOT HOW A REAL SYSTEM WORKS. ***
// Storing plain-text passwords in Java source code is only OK because
// this is a teaching example with fake demo accounts. In a real bank
// system, you would:
//   - store users in a real database,
//   - store a SALTED HASH of the password (e.g. via BCrypt), never the
//     plain password itself,
//   - compare hashes on login, never plain strings.
//
// We skip all of that here so the lesson can focus on what happens AFTER
// login succeeds: issuing and validating a JWT at the gateway.
@Component
public class DemoUserStore {

    private final Map<String, DemoUser> usersByUsername = Map.of(
            "alice", new DemoUser("alice", "password123", "CUSTOMER"),
            "bob", new DemoUser("bob", "hunter2", "CUSTOMER"),
            "admin", new DemoUser("admin", "adminpass", "ADMIN")
    );

    // Returns the matching user ONLY if both username and password match
    // exactly, otherwise returns null (login should fail).
    public DemoUser authenticate(String username, String password) {
        DemoUser user = usersByUsername.get(username);
        if (user != null && user.password().equals(password)) {
            return user;
        }
        return null;
    }
}
