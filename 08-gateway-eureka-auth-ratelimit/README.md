# Module 8 - Gateway + Eureka Discovery + Auth + Rate Limiting

This module combines everything from modules 6 and 7 into one realistic,
"enterprise-shaped" mini system:

- **Service Discovery** (Eureka) - from module 6.
- **API Gateway routing** - from module 7, but upgraded from static
  `http://` URLs to discovery-based `lb://` URLs.
- **Authentication at the gateway** - brand new in this module: a login
  endpoint issues a JWT, and the gateway checks it before letting
  requests reach a protected backend service.
- **Rate Limiting at the gateway** - also brand new: the gateway caps how
  many requests per second a client can make, using Redis.

If you have not gone through module 6 (Eureka) and module 7 (static
gateway routing) yet, it's worth doing those first - this module moves
quickly and assumes you already understand "what is a service registry?"
and "what is a route/filter?".

This module is fully **self-contained**: it has its own copy of
`eureka-server`, so you do not need module 6 running to use it.

---

## The four applications in this module

| App | Port | Role |
|---|---|---|
| `eureka-server` | 8761 | The registry / "phone book" of services. Standalone. |
| `account-service` | 8095 | Owns bank account data. **Protected** - only reachable through the gateway with a valid JWT. |
| `auth-service` | 8096 | Checks hardcoded demo logins and issues signed JWTs. **Public** - no token needed to log in. |
| `api-gateway` | 8080 | The single front door. Routes by service NAME via Eureka, checks JWTs, and rate-limits requests. |

---

## Concept 1: Service Discovery recap (`eureka-server`)

Quick recap from module 6: `eureka-server` is a small Spring Boot app
with `@EnableEurekaServer` on its main class. It acts like a phone book:

- Services **register** with it on startup ("hi, I'm `account-service`,
  here's my address").
- Services send **heartbeats** to prove they're still alive.
- Anyone can **look up a name** to find out which address(es) currently
  answer to it.

Once running, open `http://localhost:8761` in a browser to see a live
dashboard of every registered service.

---

## Concept 2: `lb://` routing (the upgrade from module 07)

In module 7, `api-gateway`'s routes looked like this:

```yaml
routes:
  - id: account-service-route
    uri: http://localhost:8093     # hardcoded address
```

That is a **hardcoded** address - it breaks the moment account-service
moves to a different port/machine, or you run several copies of it.

In this module, the same route looks like this instead (see
`api-gateway/src/main/resources/application.yml`):

```yaml
routes:
  - id: account-service-route
    uri: lb://account-service       # look this up via Eureka + load balancer
```

`lb://` stands for **"load balanced"**. It tells Spring Cloud Gateway:
"don't use this as a literal address - instead, ask Eureka which live
instance(s) are currently registered under the name `account-service`,
and send the request to one of them." If you ran three copies of
account-service, the gateway would automatically spread requests across
all three, and if one crashed, Eureka would stop returning it as an
option within seconds. **The gateway's configuration never has to change
when instances move, restart, or scale.**

The service name after `lb://` (e.g. `account-service`) must exactly
match the `spring.application.name` that the target service registered
itself under.

---

## Concept 3: JWT Authentication at the Gateway

### What is a JWT?

A JWT (JSON Web Token) is a signed, tamper-proof "ID card" for a
logged-in user. It's a string made of three dot-separated parts:

```
eyJhbGciOiJIUzI1NiJ9 . eyJzdWIiOiJhbGljZSJ9 . 4f8a2b91...
      header               claims/payload      signature
```

- The **header** says which signing algorithm was used.
- The **claims** are the actual data - e.g. "subject = alice", "role =
  CUSTOMER", "expires at 10:15am." Anyone can read this part (it is only
  base64-encoded, **not** encrypted), so a JWT should never contain
  secrets like passwords.
- The **signature** is a cryptographic stamp over the header + claims,
  computed with a **secret key** that only the issuer (`auth-service`)
  and the verifier (`api-gateway`) know. If anyone edits the claims
  (e.g. tries to change `"role":"CUSTOMER"` to `"role":"ADMIN"`), the
  signature no longer matches, and whoever checks it will reject the
  token.

The big benefit: nobody needs to store server-side session state. The
token itself carries proof of identity. This is called **stateless
authentication** - any service that knows the shared secret can verify a
token on its own, without a database lookup or a call back to
`auth-service`.

### How login works here (`auth-service`)

`auth-service` has two hardcoded demo users (see
`DemoUserStore.java`):

| username | password | role |
|---|---|---|
| `alice` | `password123` | CUSTOMER |
| `bob` | `hunter2` | CUSTOMER |
| `admin` | `adminpass` | ADMIN |

`POST /api/auth/login` with a matching username/password returns a
signed JWT valid for **15 minutes** (see `jwt.expiration-minutes` in
`auth-service/application.yml`). Wrong credentials return `401`.

### Why does authentication live at the GATEWAY, not inside account-service?

Every request to a protected service has to pass through the gateway -
there's no other way in. That makes the gateway the perfect single
choke point to enforce "do you have a valid token?" **once**, instead of
every backend service (there could be dozens in a real bank) each
re-implementing (and possibly getting wrong) its own copy of that same
check. This is often called **"authenticate once at the edge, pass
identity downstream as a trusted header."**

See `api-gateway/src/main/java/com/bank/apigateway/filter/AuthenticationGatewayFilterFactory.java`
- a custom `GatewayFilter` we wrote ourselves. For every request to
`/api/accounts/**`, it:

1. Looks for an `Authorization: Bearer <token>` header. **Missing ->
   401**, and the request never reaches account-service.
2. Validates the JWT's signature and expiry using the **same shared
   secret** (`jwt.secret`) that `auth-service` used to sign it.
   **Invalid or expired -> 401.**
3. If valid, forwards the request to account-service, and adds a new
   header, `X-Authenticated-User: <username>`, extracted from the
   token. account-service can trust this header (since it's only ever
   reachable through the gateway) without needing to parse or validate
   any JWT itself.

The `/api/auth/**` route (the login endpoint itself) does **not** have
this filter attached - it's intentionally public, since you can't be
asked to prove who you are before you've logged in.

> **Secret management, honestly:** both `auth-service` and `api-gateway`
> have the exact same `jwt.secret` string hardcoded in their
> `application.yml`. In a real company, this would be a mistake - that
> secret would live in a secrets manager (HashiCorp Vault, AWS Secrets
> Manager, Kubernetes Secrets, ...) and be injected as an environment
> variable at deploy time, then rotated periodically. We hardcode it in
> both files here purely so this lesson runs with zero extra
> infrastructure for secrets. Look for the "SECURITY NOTE FOR LEARNERS"
> comments in the code for more detail.

---

## Concept 4: Rate Limiting at the Gateway

### What is rate limiting, and why does it matter?

Rate limiting caps how many requests a client can send in a given time
window. Without it, one client - a buggy retry loop, a misconfigured
script, or an actual attacker - could send thousands of requests per
second and overwhelm a backend service, degrading it (or crashing it)
for **every** other user, not just that one client. Rate limiting
protects the backend by saying "no more than N requests/sec from you,
please," and rejecting the excess automatically.

### How it works here

Spring Cloud Gateway ships a ready-made `RequestRateLimiter` filter. The
standard implementation is `RedisRateLimiter`, which stores each
client's request counters in Redis - this is important if you ever run
**multiple** gateway instances, since a plain in-memory counter would
give each gateway instance its own separate quota, silently multiplying
the real limit.

This is why a `redis` service was added to the **root**
`docker-compose.yml` (see below for how to start it), and why
`api-gateway`'s pom.xml includes `spring-boot-starter-data-redis-reactive`.

See `api-gateway/src/main/java/com/bank/apigateway/config/RateLimiterConfig.java`
for the two beans that configure it:

```java
@Bean
public RedisRateLimiter accountServiceRateLimiter() {
    return new RedisRateLimiter(3, 5, 1);
    //                           ^  ^  ^
    //          replenishRate ---+  |  |
    //          burstCapacity ------+  |
    //          requestedTokens -------+ (cost per request, always 1 here)
}
```

### The token bucket algorithm: `replenishRate` and `burstCapacity`

`RedisRateLimiter` uses the classic **token bucket** algorithm. Imagine a
bucket that holds tokens, and every request has to take one token out of
the bucket to be let through:

- **`replenishRate`** - how many tokens get added back into the bucket
  **every second**. This is your steady-state allowed rate. In this
  module, `replenishRate = 3` means "on average, 3 requests/sec are
  allowed forever, as long as the bucket doesn't run dry."
- **`burstCapacity`** - the **maximum** number of tokens the bucket can
  ever hold. This allows short bursts above the steady rate. In this
  module, `burstCapacity = 5` means "you can fire off up to 5 requests
  instantly if the bucket had built up that many tokens by sitting
  idle," even though the long-term average is only 3/sec.

We deliberately picked small numbers here so you can trip the limit in
a few seconds during the walkthrough below. A real production system
would likely use much higher numbers.

### Per-user vs. per-IP: who are we limiting?

`RequestRateLimiter` needs a `KeyResolver` to decide what "bucket" to
check for each request - i.e., what counts as "one client." This module
uses both strategies, preferring the first when possible (see
`userOrIpKeyResolver` in `RateLimiterConfig.java`):

1. **Per authenticated user** (preferred, once logged in) - if the
   request carries a valid JWT, we rate-limit by the username inside
   it. This is usually the better choice once authentication exists:
   several users behind the same office/coffee-shop IP address (NAT)
   won't unfairly share one quota, and a single user switching networks
   still gets a consistent quota.
2. **Per remote IP address** (fallback) - used when there's no valid
   token yet. Still gives some protection against a single machine
   hammering the gateway.

### What does hitting the limit look like?

When a client exceeds the configured rate, Spring Cloud Gateway
**automatically** responds with **`HTTP 429 Too Many Requests`** - no
extra code is needed to produce that response; it's built into the
`RequestRateLimiter` filter. Seeing `429` in the walkthrough below means
rate limiting is working correctly.

---

## How to run everything

You need **four** terminal windows/tabs, plus Redis running via Docker.
All commands below assume you're in the repository root:
`/Users/ahmetcanturan/projects/java-learning/java-microservices`.

### Step 0: build everything once

```bash
mvn -f 08-gateway-eureka-auth-ratelimit/pom.xml clean package -DskipTests
```

### Step 1: start Redis (via the root docker-compose.yml)

A `redis` service was added to the root `docker-compose.yml` for this
module (alongside the existing `rabbitmq` service used by module 4,
which is untouched):

```bash
docker compose up redis
```

Leave this running in its own terminal tab (or add `-d` to run it in the
background: `docker compose up -d redis`).

### Step 2: start eureka-server, check the dashboard

Terminal 1:
```bash
mvn -f 08-gateway-eureka-auth-ratelimit/eureka-server/pom.xml spring-boot:run
```

Wait for `Started EurekaServerApplication`, then open
`http://localhost:8761` in a browser. The instance list should be empty
for now.

### Step 3: start auth-service and account-service

Terminal 2:
```bash
mvn -f 08-gateway-eureka-auth-ratelimit/auth-service/pom.xml spring-boot:run
```

Terminal 3:
```bash
mvn -f 08-gateway-eureka-auth-ratelimit/account-service/pom.xml spring-boot:run
```

Refresh `http://localhost:8761` - you should now see both
**AUTH-SERVICE** and **ACCOUNT-SERVICE** listed, each with 1 instance.

### Step 4: start api-gateway

Terminal 4:
```bash
mvn -f 08-gateway-eureka-auth-ratelimit/api-gateway/pom.xml spring-boot:run
```

Wait for `Started ApiGatewayApplication`. The gateway is now listening on
port `8080`, in front of both services, resolving their addresses via
Eureka on every request.

---

## Hands-on walkthrough (do these in order)

### 5. Log in and grab a JWT

```bash
curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"alice","password":"password123"}'
```

Expected response (your token string will differ):
```json
{"token":"eyJhbGciOiJIUzI1NiJ9...","username":"alice","role":"CUSTOMER"}
```

Save the token into a shell variable so the next commands are easy to
copy/paste:
```bash
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"alice","password":"password123"}' | python3 -c "import sys,json; print(json.load(sys.stdin)['token'])")
echo $TOKEN
```

### 6. Call the protected endpoint WITHOUT a token -> expect 401

```bash
curl -i http://localhost:8080/api/accounts/1
```

Expected: `HTTP/1.1 401 Unauthorized`, with a small JSON error body. This
proves account-service was never even reached - the gateway's
`AuthenticationGatewayFilterFactory` rejected the request immediately.

### 7. Call the protected endpoint WITH the token -> expect success

```bash
curl -i http://localhost:8080/api/accounts/1 \
  -H "Authorization: Bearer $TOKEN"
```

Expected: `HTTP/1.1 200 OK`, with account details:
```json
{"accountId":1,"ownerName":"Alice Johnson","balance":15234.5,"requestedBy":"alice"}
```

`"requestedBy":"alice"` proves the gateway extracted the username from
your JWT and forwarded it downstream as the `X-Authenticated-User`
header - account-service never touched your token directly.

### 8. Trip the rate limiter -> expect 429s

Call the same endpoint rapidly, more than `burstCapacity` (5) times in
quick succession:

```bash
for i in $(seq 1 10); do
  curl -s -o /dev/null -w "%{http_code}\n" http://localhost:8080/api/accounts/1 \
    -H "Authorization: Bearer $TOKEN"
done
```

Expected output: the first several calls return `200`, then once the
bucket runs out of tokens, you should start seeing `429` (Too Many
Requests) for the rest - something like:
```
200
200
200
200
200
429
429
429
429
429
```

(Exact counts may vary slightly depending on timing, since tokens
replenish at 3/sec while you're making calls.) Wait a couple of seconds
and try again - the bucket will have refilled and you'll see `200`s
again.

---

## Project layout

```
08-gateway-eureka-auth-ratelimit/
  pom.xml                              <- groups the four apps together (packaging = pom)
  eureka-server/
    pom.xml
    src/main/java/com/bank/eurekaserver/EurekaServerApplication.java
    src/main/resources/application.yml       <- server.port = 8761
  account-service/
    pom.xml
    src/main/java/com/bank/accountservice/
      AccountServiceApplication.java
      controller/AccountController.java
      model/Account.java
    src/main/resources/application.yml       <- server.port = 8095
  auth-service/
    pom.xml                            <- includes jjwt-api / jjwt-impl / jjwt-jackson
    src/main/java/com/bank/authservice/
      AuthServiceApplication.java
      controller/AuthController.java
      model/LoginRequest.java, LoginResponse.java, DemoUser.java
      security/DemoUserStore.java      <- hardcoded demo users
      security/JwtIssuer.java          <- signs new JWTs
    src/main/resources/application.yml       <- server.port = 8096, jwt.secret
  api-gateway/
    pom.xml                            <- spring-cloud-starter-gateway (reactive, no
                                           spring-boot-starter-web) + redis-reactive + jjwt
    src/main/java/com/bank/apigateway/
      ApiGatewayApplication.java
      filter/AuthenticationGatewayFilterFactory.java   <- custom auth GatewayFilter
      security/JwtValidator.java        <- verifies JWTs using the shared secret
      config/RateLimiterConfig.java     <- RedisRateLimiter + KeyResolver beans
    src/main/resources/application.yml  <- server.port = 8080, lb:// routes, jwt.secret
```

---

## Where to go next

This module is the "capstone" combination of gateway + discovery + auth +
rate limiting. From here, you could explore:

- Adding **authorization** (not just authentication) - e.g. only letting
  users with role `ADMIN` call certain routes, using the `role` claim
  already embedded in the JWT.
- Running **multiple instances** of account-service (like module 6 did
  with loan-service) and watching the gateway load-balance across them
  automatically, same as before, but now with auth and rate limiting
  layered on top.
- Swapping the hardcoded `jwt.secret` / demo users for a real identity
  provider (e.g. Keycloak, Auth0) - the gateway-side validation logic
  stays conceptually the same, just pointed at a different token issuer.
