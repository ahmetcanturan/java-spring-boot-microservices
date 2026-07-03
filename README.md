# Java Microservices Learning Path (Banking Examples)

This repository is a hands-on course for learning Java microservices with
**Spring Boot 3 (Java 21)**. Every example uses a simple banking domain
(accounts, cards, loans, payments, transfers) so the code feels realistic
instead of abstract.

Each numbered folder is one self-contained module. Modules get harder as the
numbers go up. Every module has:

- Its own `README.md` explaining the topic in simple English, with a
  step-by-step hands-on exercise and exact `curl` commands to try.
- Two or more small Spring Boot services you run yourself.
- Lots of short, simple-English code comments explaining *why*, not just *what*.

You do not need to read this whole repository at once. Go module by module,
in order, and actually run each one before moving to the next.

## How this repo is organized

This is one Maven multi-module project. The root [pom.xml](pom.xml) is the
parent for every module - it pins the Java version (21), the Spring Boot
version, and the Spring Cloud version in one place, so individual modules
don't repeat that setup.

Each module folder (e.g. `01-restclient-basics`) is itself a small Maven
"aggregator" (it doesn't contain code, just groups its services together).
Inside it you'll find the actual runnable Spring Boot apps, each with its own
`pom.xml`.

```
java-microservices/
  pom.xml                     <- shared parent (Java 21, Spring Boot, Spring Cloud versions)
  docker-compose.yml           <- shared infra: RabbitMQ, Redis
  01-restclient-basics/
  02-openfeign-basics/
  03-timeout-retry-circuitbreaker/
  04-event-driven-rabbitmq/
  05-config-server/
  06-eureka-discovery/
  07-gateway-static-routing/
  08-gateway-eureka-auth-ratelimit/
  09-resilience4j-deep-dive/
```

You can build everything at once from the repo root:

```bash
mvn clean package -DskipTests
```

Or build/run just one module by `cd`-ing into its folder - each module's own
`README.md` tells you exactly how.

## Requirements

- Java 21 (check with `java -version`)
- Maven (check with `mvn -version`)
- Docker + Docker Compose, only needed for module 04 (RabbitMQ) and module 08
  (Redis) - `docker compose up rabbitmq` or `docker compose up redis` from
  the repo root.

## The learning path

### Part 1 - Talking between services (synchronous HTTP)

| # | Module | What you learn |
|---|--------|-----------------|
| 01 | [restclient-basics](01-restclient-basics) | Spring's modern `RestClient` - the plain, manual way to call another service over HTTP. |
| 02 | [openfeign-basics](02-openfeign-basics) | OpenFeign - a declarative HTTP client. You write an interface, Spring writes the HTTP calling code for you. |
| 03 | [timeout-retry-circuitbreaker](03-timeout-retry-circuitbreaker) | What happens when the other service is slow or down. Timeout, Retry, and Circuit Breaker basics with Resilience4j, on top of Feign. |

### Part 2 - Talking between services (asynchronous / events)

| # | Module | What you learn |
|---|--------|-----------------|
| 04 | [event-driven-rabbitmq](04-event-driven-rabbitmq) | Spring AMQP (RabbitMQ): Publisher, Consumer, Dead Letter Queue, and Retry Queue. Services stop calling each other directly and instead react to events. |

### Part 3 - Real enterprise Spring Cloud

| # | Module | What you learn |
|---|--------|-----------------|
| 05 | [config-server](05-config-server) | Spring Cloud Config Server - external, centralized configuration, refreshable without restarting your app. |
| 06 | [eureka-discovery](06-eureka-discovery) | Eureka Service Discovery - services find each other by name instead of hardcoded URLs, and calls load-balance across instances. |
| 07 | [gateway-static-routing](07-gateway-static-routing) | Spring Cloud Gateway as a single entry point, with static (hardcoded) routes. |
| 08 | [gateway-eureka-auth-ratelimit](08-gateway-eureka-auth-ratelimit) | The Gateway upgraded: routes resolved via Eureka (`lb://`), JWT authentication enforced at the edge, and Redis-backed rate limiting. |
| 09 | [resilience4j-deep-dive](09-resilience4j-deep-dive) | The full Resilience4j toolbox side by side: Circuit Breaker, Retry, Bulkhead, and Rate Limiter, each with its own demo endpoint. |

## Suggested order

Go through the modules in numeric order - each one deliberately builds on
ideas from the previous ones and calls them out in comments (e.g. module 06
explicitly reminds you how module 02 did the same call with a hardcoded URL).

1. **01 -> 02**: same kind of call (one banking service asking another for
   data), first done by hand (`RestClient`), then done declaratively (`Feign`).
2. **03**: what to do when that call fails or hangs.
3. **04**: a completely different style of communication - not "ask and
   wait," but "announce what happened and let others react."
4. **05 -> 06 -> 07 -> 08**: the enterprise scaffolding real companies put
   around all of the above - central config, service discovery, and a
   gateway, built up piece by piece instead of all at once.
5. **09**: revisit resilience, now with the full picture (all four patterns
   together) once you're comfortable with the basics from module 03.

## A note on style

To keep each module focused on its one topic, later modules sometimes
re-declare a simpler version of something from an earlier module (for
example, several modules have their own tiny `account-service`). This is
intentional - every module folder is meant to be run **on its own**, without
needing another module folder to also be running.
