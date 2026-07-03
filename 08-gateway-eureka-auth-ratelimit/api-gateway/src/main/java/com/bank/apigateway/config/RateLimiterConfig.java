package com.bank.apigateway.config;

import com.bank.apigateway.security.JwtValidator;
import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.cloud.gateway.filter.ratelimit.RedisRateLimiter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import reactor.core.publisher.Mono;

import java.util.Optional;

// ---------------------------------------------------------------------
// WHAT IS RATE LIMITING, AND WHY DOES IT MATTER?
// ---------------------------------------------------------------------
// Rate limiting means putting a cap on how many requests a given client
// can send in a given time window. Without it, a single client - whether
// a buggy retry loop, a misconfigured script, or an actual attacker -
// could send thousands of requests per second and overwhelm a backend
// service, slowing it down or crashing it for EVERYONE, not just that
// one client. Rate limiting protects the backend by saying "no more than
// N requests per second from you, please" and rejecting the excess with
// HTTP 429 (Too Many Requests) instead of forwarding them.
//
// Spring Cloud Gateway ships a ready-made RequestRateLimiter filter. The
// standard, most common implementation of it is RedisRateLimiter, which
// stores each client's request counters in Redis (so the limit is
// correctly shared even if you run MULTIPLE gateway instances - a plain
// in-memory counter would let each gateway instance allow its own
// separate quota, defeating the point). This is why we added a Redis
// service to the project's docker-compose.yml.
//
// ---------------------------------------------------------------------
// THE TOKEN BUCKET ALGORITHM: replenishRate and burstCapacity
// ---------------------------------------------------------------------
// RedisRateLimiter uses the "token bucket" algorithm. Imagine a bucket
// that holds tokens, and every request must take one token out of the
// bucket to be allowed through:
//
//   - replenishRate: how many tokens are added back into the bucket
//     EVERY SECOND. This is your steady-state allowed rate - e.g.
//     replenishRate = 3 means "on average, 3 requests per second are
//     allowed, forever, as long as the bucket doesn't run dry".
//
//   - burstCapacity: the MAXIMUM number of tokens the bucket can ever
//     hold at once. This allows short BURSTS above the steady rate - e.g.
//     burstCapacity = 5 means "you can fire off up to 5 requests
//     instantly (using up all saved-up tokens), even though the steady
//     rate is only 3/sec", as long as the bucket had built up that many
//     tokens by sitting idle.
//
// In this module we deliberately pick SMALL numbers (replenishRate = 3,
// burstCapacity = 5) so you can trip the limit almost instantly with a
// quick manual test (see README.md's rate-limiting walkthrough) - a real
// production system would likely use much higher numbers.
@Configuration
public class RateLimiterConfig {

    // Registers the RedisRateLimiter as a Spring bean named
    // "accountServiceRateLimiter". application.yml's route filter config
    // references it by this bean name under
    // "filters: - name: RequestRateLimiter, args: rate-limiter: #{@accountServiceRateLimiter}".
    @Bean
    public RedisRateLimiter accountServiceRateLimiter() {
        // Arguments: (replenishRate, burstCapacity, requestedTokens)
        //   - replenishRate    = 3  -> 3 tokens/sec added back steadily
        //   - burstCapacity    = 5  -> bucket can hold at most 5 tokens
        //   - requestedTokens  = 1  -> each request costs 1 token
        return new RedisRateLimiter(3, 5, 1);
    }

    // ---------------------------------------------------------------------
    // KEY RESOLVER: WHO are we rate-limiting BY?
    // ---------------------------------------------------------------------
    // RequestRateLimiter needs to know what "bucket" to check/decrement
    // for each incoming request - i.e., what identifies "one client" for
    // rate-limiting purposes. Spring Cloud Gateway calls this a
    // KeyResolver. There are two common choices:
    //
    //   1. PER-USER (by authenticated username): once you know WHO is
    //      calling (because they sent a valid JWT), you can give each
    //      logged-in user their own fair quota. This is usually BETTER
    //      once authentication exists, because:
    //        - Multiple users behind the same company/coffee-shop IP
    //          address (NAT) don't unfairly share one quota.
    //        - A single user switching IPs/networks still gets a
    //          consistent quota.
    //        - It directly targets "is THIS user making too many calls?"
    //          which is usually what you actually care about.
    //
    //   2. PER-IP-ADDRESS (fallback): if there's no valid token (or the
    //      route is public, like /api/auth/login), we can't identify a
    //      user yet, so the best we can do is rate-limit by the caller's
    //      network address. This still protects against a single machine
    //      hammering the gateway, even before login.
    //
    // Below, we prefer #1 (per-user) when a valid JWT is present, and
    // fall back to #2 (per-IP) otherwise - giving reasonable protection
    // either way.
    @Bean
    public KeyResolver userOrIpKeyResolver(JwtValidator jwtValidator) {
        return exchange -> {
            String authHeader = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);

            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                String token = authHeader.substring(7);
                Optional<String> username = jwtValidator.validateAndExtractUsername(token);
                if (username.isPresent()) {
                    // Rate-limit this request against the "alice" bucket,
                    // "bob" bucket, etc - one bucket per authenticated user.
                    return Mono.just("user:" + username.get());
                }
            }

            // No valid token available (e.g. this request is actually
            // going to be rejected as 401 by AuthenticationGatewayFilterFactory
            // anyway, or this route is public) - fall back to the caller's
            // remote IP address as the rate-limiting key.
            String remoteAddress = exchange.getRequest().getRemoteAddress() != null
                    ? exchange.getRequest().getRemoteAddress().getAddress().getHostAddress()
                    : "unknown";
            return Mono.just("ip:" + remoteAddress);
        };
    }
}
