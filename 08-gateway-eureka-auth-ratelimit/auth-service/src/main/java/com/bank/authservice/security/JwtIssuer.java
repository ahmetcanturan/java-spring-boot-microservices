package com.bank.authservice.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

// ---------------------------------------------------------------------
// WHAT IS A JWT? (JSON Web Token)
// ---------------------------------------------------------------------
// A JWT is basically a small, self-contained "ID card" for a logged-in
// user. It is a string made of three parts separated by dots, like:
//
//   eyJhbGciOiJIUzI1NiJ9 . eyJzdWIiOiJhbGljZSJ9 . 4f8a2b91...
//   (header, base64)       (claims/payload, b64)  (signature)
//
//   - HEADER:    says which algorithm was used to sign this token.
//   - CLAIMS:    the actual data - e.g. "subject = alice", "role =
//     CUSTOMER", "expires at 10:15am". Anyone can read this part (it is
//     just base64-encoded JSON, NOT encrypted!), so never put secrets
//     like passwords inside a JWT's claims.
//   - SIGNATURE: a cryptographic signature over the header + claims,
//     computed using a SECRET KEY that only the issuer (auth-service)
//     and the verifier (api-gateway) know. This is the part that makes
//     a JWT trustworthy: if anyone tampers with the claims (e.g. changes
//     "role: CUSTOMER" to "role: ADMIN"), the signature will no longer
//     match, and whoever checks it (the gateway) will reject the token.
//
// The big benefit: the server does NOT need to remember "who is logged
// in" in some server-side session store. The token ITSELF carries proof
// of identity, signed so it can't be forged or edited. This is called
// "stateless authentication" - any service that knows the shared secret
// can verify a token, without calling back to auth-service or a shared
// database.
//
// This class creates (signs) JWTs. The gateway (a DIFFERENT app) will
// later VALIDATE tokens using the exact same secret key - see
// JwtAuthenticationFilter / JwtValidator over there.
@Component
public class JwtIssuer {

    // The shared secret key used to SIGN tokens here, and to VERIFY them
    // in api-gateway. Both services must use the EXACT SAME STRING, or
    // signature verification will always fail.
    //
    // *** SECURITY NOTE FOR LEARNERS ***
    // In a real system, this secret would NEVER be committed to source
    // control in a plain application.yml file like this. It would live in
    // a secrets manager (e.g. HashiCorp Vault, AWS Secrets Manager, or at
    // minimum an environment variable injected at deploy time), and would
    // be rotated periodically. We hardcode it here in config purely to
    // keep this lesson simple and runnable with zero extra infrastructure
    // for secrets.
    private final SecretKey signingKey;

    // How long a token stays valid after being issued, in minutes.
    private final long expirationMinutes;

    public JwtIssuer(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.expiration-minutes:15}") long expirationMinutes) {
        // Keys.hmacShaKeyFor(...) builds an HMAC-SHA key object from our
        // plain secret string's raw bytes. HMAC signing means the SAME key
        // both signs and verifies the token (as opposed to public/private
        // key signing, which uses two different keys). It's simpler and
        // perfectly fine when issuer and verifier are services you trust
        // and can share a secret between - exactly our situation here.
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMinutes = expirationMinutes;
    }

    // Builds and signs a brand-new JWT for a successfully-logged-in user.
    public String issueToken(String username, String role) {
        Instant now = Instant.now();
        Instant expiry = now.plusSeconds(expirationMinutes * 60);

        return Jwts.builder()
                // "subject" is the standard JWT claim for "who is this
                // token about?" - we put the username here.
                .subject(username)
                // A custom claim we made up ourselves: the user's role.
                // api-gateway (or account-service, if it wanted to) could
                // read this to make authorization decisions later (e.g.
                // "only ADMIN can call this endpoint") - not used for that
                // in this simple lesson, but shown here for realism.
                .claim("role", role)
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                // Sign with our shared secret key. This is what makes the
                // token tamper-proof - change ANY character in the header
                // or claims and this signature will no longer validate.
                .signWith(signingKey)
                .compact();
    }
}
