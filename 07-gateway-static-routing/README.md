# Module 7: Gateway Static Routing

Welcome to module 7! This module introduces one of the most important
pieces of a microservices system: the **API Gateway**.

Up until now (modules 1-6), if you wanted to call `account-service` or
`card-service`, you had to know their exact host and port yourself. In
this module, we put a **gateway** in front of both services. From now on,
a client only ever needs to know ONE address - the gateway's - and the
gateway figures out where to actually send each request.

This module intentionally keeps things simple: routes are **static**
(hardcoded addresses in a YAML file). There is no service discovery yet.
Module 08 upgrades this exact same gateway to use **Eureka** (looking up
service addresses by name instead of hardcoding them), and also adds
**authentication** and **rate limiting**. Learn this simple version first!

## What this module teaches

Three independent Spring Boot applications:

1. **account-service** (port `8093`)
   - Owns bank account data (owner name, balance).
   - `GET /api/accounts` -> list all accounts.
   - `GET /api/accounts/{id}` -> one account's details.

2. **card-service** (port `8094`)
   - Owns bank card data (masked card number, card type, status).
   - `GET /api/cards/account/{accountId}` -> list of cards for that account.

3. **api-gateway** (port `8080`) - **the star of this module**
   - Uses `spring-cloud-starter-gateway` (the modern, REACTIVE Spring Cloud
     Gateway - not the older, legacy Zuul gateway).
   - Defines two **static routes** in `application.yml` that forward
     requests to account-service and card-service.
   - Adds response/request headers via built-in filters, so you can prove
     a request really passed through the gateway.
   - Runs one custom Java `GlobalFilter` that logs every request that
     passes through it, and which backend URI it was routed to.

Neither account-service nor card-service know the gateway exists. They are
completely ordinary Spring Boot web apps. That's an important point: a
gateway sits **in front of** your services - it does not require your
services to change at all.

## What is an API Gateway?

Picture a bank building with several departments - accounts, cards, loans
- each behind its own door, in its own room. If every customer had to
personally learn which door led to which department, that would be
confusing, and it would break the moment a department moved to a
different room.

Real banks solve this with **one reception desk / front door**. You walk
in, say what you need, and the receptionist sends you to the right place.
You never need to know the internal layout of the building.

An **API Gateway** is exactly that "front desk," but for HTTP requests:

- Clients (mobile apps, web frontends, curl, anything) only ever call
  **one address**: the gateway (`http://localhost:8080` in this module).
- The gateway looks at the **path** of the incoming request and decides
  which backend microservice should actually handle it.
- It forwards ("proxies") the request there, waits for the response, and
  sends that response back to the client.
- The client never talks to account-service or card-service directly -
  it doesn't even need to know they exist as separate applications.

### Why not let clients call each microservice directly?

If clients called account-service and card-service directly, they would
need to:

- Know every single service's exact host and port, and update that
  whenever something moves.
- Handle CORS (Cross-Origin Resource Sharing) configuration separately,
  per service.
- Duplicate authentication/authorization logic in every service (or
  trust every single service team to implement it correctly and
  consistently).
- Duplicate other cross-cutting concerns, like rate limiting, logging,
  and response header conventions, in every service.

A gateway centralizes all of that in **one place**, so each backend
service can stay focused on its own business logic, and clients only deal
with one address and one consistent set of behaviours.

## What is a Route?

A **route** is a rule that says:

> "IF an incoming request's path matches X, THEN forward it to backend
> address Y."

Look at `api-gateway/src/main/resources/application.yml`:

```yaml
spring:
  cloud:
    gateway:
      routes:
        - id: account-service-route
          uri: http://localhost:8093
          predicates:
            - Path=/api/accounts/**
          filters:
            - AddResponseHeader=X-Gateway-Processed-By, api-gateway
            - AddRequestHeader=X-Request-Source, api-gateway

        - id: card-service-route
          uri: http://localhost:8094
          predicates:
            - Path=/api/cards/**
          filters:
            - AddResponseHeader=X-Gateway-Processed-By, api-gateway
            - AddRequestHeader=X-Request-Source, api-gateway
```

In plain English, these two routes say:

1. "Any request to a path starting with `/api/accounts/` -> send it to
   `http://localhost:8093`" (account-service).
2. "Any request to a path starting with `/api/cards/` -> send it to
   `http://localhost:8094`" (card-service).

- `id` is just a human-friendly name for the route, used in logs/docs.
- `uri` is the real backend address. **This module hardcodes it** - that
  is what "static routing" means. If account-service's port ever
  changed, you would have to manually edit this file and restart the
  gateway. Module 08 fixes that by asking Eureka for the address instead
  (`uri: lb://account-service`), so the gateway always finds the service
  wherever it currently is.
- `predicates` are the condition(s) that must be true for the route to
  match. `Path=/api/accounts/**` means "the request path starts with
  `/api/accounts/`".

## What is a Filter?

A **filter** is something that changes the request and/or the response
as it passes through the gateway. Filters are how a gateway does anything
beyond "just forward the request." There are two kinds in this module:

1. **Route-level filters (YAML)** - configured per route, like the two
   used above:
   - `AddResponseHeader=X-Gateway-Processed-By, api-gateway` adds a header
     to the **response** sent back to the client. This is your proof that
     the response really came back through the gateway (curl it with
     `-v` and look for it - account-service and card-service never add
     this header themselves).
   - `AddRequestHeader=X-Request-Source, api-gateway` adds a header to the
     **request** before it reaches the backend service. A real backend
     service could check this header to tell "did this call come through
     our official gateway, or did someone call me directly?"

2. **Global filter (Java class)** - see
   `api-gateway/src/main/java/com/bank/apigateway/filter/RequestLoggingGlobalFilter.java`.
   Unlike route-level filters, a `GlobalFilter` automatically applies to
   **every route, for every request**, with no YAML wiring needed. This
   filter logs the path the client asked for and the exact backend URI
   the gateway decided to forward it to - for every single request that
   comes through. This is the concrete "single entry point" lesson: one
   filter, applied globally, sees 100% of the traffic entering the whole
   system.

Later, in **module 08**, you'll add more powerful filters: one that
checks an authentication token before letting a request continue, and
one that rejects requests that come in too fast (rate limiting). Those
are just more filters, using the exact same idea you're learning here.

## How to run everything

You need **three** terminal windows/tabs: one each for account-service,
card-service, and api-gateway.

### Step 0: build everything once

From the `07-gateway-static-routing` folder:

```bash
cd 07-gateway-static-routing
mvn clean package -DskipTests
```

### Step 1: start account-service and card-service

Terminal 1:
```bash
cd 07-gateway-static-routing/account-service
mvn spring-boot:run
```

Terminal 2:
```bash
cd 07-gateway-static-routing/card-service
mvn spring-boot:run
```

Wait for `Started AccountServiceApplication` and
`Started CardServiceApplication` in each terminal.

### Step 2: start api-gateway

Terminal 3:
```bash
cd 07-gateway-static-routing/api-gateway
mvn spring-boot:run
```

Wait for `Started ApiGatewayApplication`. The gateway is now listening on
port `8080`, in front of the two services on `8093` and `8094`.

> Tip: you can also run each jar directly after packaging, e.g.
> `java -jar account-service/target/account-service.jar`,
> `java -jar card-service/target/card-service.jar`, and
> `java -jar api-gateway/target/api-gateway.jar`.

## Hands-on walkthrough (do these in order)

### 1. Call account-service DIRECTLY (no gateway involved)

This proves account-service works completely on its own:

```bash
curl http://localhost:8093/api/accounts/1
```

Expected response:
```json
{"accountId":"1","ownerName":"Alice Johnson","balance":2500.00}
```

### 2. Call card-service DIRECTLY too

```bash
curl http://localhost:8094/api/cards/account/1
```

Expected response:
```json
[
  {"cardNumber":"**** **** **** 1111","cardType":"DEBIT","status":"ACTIVE","accountId":"1"},
  {"cardNumber":"**** **** **** 1112","cardType":"CREDIT","status":"ACTIVE","accountId":"1"}
]
```

### 3. Now call the SAME account data, but THROUGH the gateway

```bash
curl http://localhost:8080/api/accounts/1
```

You should get **the exact same JSON** as step 1:
```json
{"accountId":"1","ownerName":"Alice Johnson","balance":2500.00}
```

The difference: this time your request went to port `8080` (the
gateway), matched the `account-service-route` (because the path starts
with `/api/accounts/`), and the gateway forwarded it to
`http://localhost:8093` behind the scenes. You, the client, only had to
know port `8080`.

Try the cards route through the gateway too:
```bash
curl http://localhost:8080/api/cards/account/1
```
Same JSON as step 2, but again via the single entry point on `8080`.

### 4. Prove the request really passed through the gateway (`curl -v`)

```bash
curl -v http://localhost:8080/api/accounts/1
```

Look through the response headers (lines starting with `<` in `curl -v`
output). You should see:
```
< X-Gateway-Processed-By: api-gateway
```

This header is added by the `AddResponseHeader` filter on the route -
account-service itself never sets this header. Seeing it proves your
response was shaped by the gateway on its way back to you.

(You can do the same thing in a browser's Developer Tools -> Network tab
-> click the request -> look at Response Headers.)

### 5. Check the gateway's console logs for the routing decision

Look at Terminal 3 (where api-gateway is running) after making the calls
above. You should see log lines like:

```
Gateway received request for /api/accounts/1, forwarding to http://localhost:8093/api/accounts/1
Gateway received request for /api/cards/account/1, forwarding to http://localhost:8094/api/cards/account/1
```

These lines come from our custom `RequestLoggingGlobalFilter` Java class
- **not** from any YAML configuration. It runs for every single request
that enters the gateway, which is exactly what makes the gateway a true
"single entry point": one piece of code that sees all the traffic coming
into the whole system, and can tell you (or later, enforce something
about) where every request is headed.

### Bonus: try a path that does not match any route

```bash
curl -i http://localhost:8080/api/nonexistent/1
```

You should get a `404 Not Found` from the gateway itself, and in the
gateway's console you should see:
```
Gateway received request for /api/nonexistent/1, but NO route matched it
```

### Bonus: try a missing account (404 from the real service, via the gateway)

```bash
curl -i http://localhost:8080/api/accounts/999
```

Account `999` does not exist, so account-service returns `404 Not Found`
- and the gateway simply passes that response straight back to you,
unchanged (aside from adding its own headers).

## Project layout

```
07-gateway-static-routing/
  pom.xml                          <- groups the three apps together (packaging = pom)
  account-service/
    pom.xml
    src/main/java/com/bank/accountservice/
      AccountServiceApplication.java
      controller/AccountController.java
      service/AccountService.java
      model/Account.java
    src/main/resources/application.yml   <- server.port = 8093
  card-service/
    pom.xml
    src/main/java/com/bank/cardservice/
      CardServiceApplication.java
      controller/CardController.java
      service/CardService.java
      model/Card.java, CardType.java, CardStatus.java
    src/main/resources/application.yml   <- server.port = 8094
  api-gateway/
    pom.xml                        <- depends on spring-cloud-starter-gateway
                                       (reactive, no spring-boot-starter-web!)
    src/main/java/com/bank/apigateway/
      ApiGatewayApplication.java
      filter/RequestLoggingGlobalFilter.java   <- custom GlobalFilter, logs every request
    src/main/resources/application.yml   <- server.port = 8080, static routes + filters
```

## Where to go next

**Module 08 (gateway-eureka-auth-ratelimit)** takes this exact same
gateway idea and makes it production-shaped:

- Instead of hardcoding `uri: http://localhost:8093`, the gateway will
  ask **Eureka** "where is account-service right now?" for every
  request, so services can move, restart, or scale up/down without
  anyone needing to touch the gateway's configuration.
- It adds a real **authentication filter** (checking a token before
  letting a request through).
- It adds **rate limiting** (rejecting a client that sends too many
  requests too quickly).

Everything you learned here about routes and filters still applies -
module 08 just makes the `uri` dynamic and adds more (and smarter)
filters on top.
