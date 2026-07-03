# Module 2 - OpenFeign Basics

This module teaches **Spring Cloud OpenFeign**: a *declarative* way for one
Spring Boot service to call another one over HTTP.

## What "declarative" means (and how this compares to Module 01)

In **Module 01 (RestClient Basics)**, `account-service` called `card-service`
by writing manual HTTP client code, something like:

```java
cardServiceRestClient.get()
    .uri("/api/cards/customer/{id}", customerId)
    .retrieve()
    .body(new ParameterizedTypeReference<List<CardResponse>>() {});
```

You had to build the request step by step: pick the URI, call `.retrieve()`,
tell it what type to convert the JSON into, and so on. This is called an
**imperative** style - you write out every step yourself.

In **this module**, `customer-service` calls `loan-service` completely
differently. Instead of writing that chain of code, we just write a plain
Java **interface** and annotate one method:

```java
@FeignClient(name = "loan-service", url = "${loan-service.url}")
public interface LoanServiceClient {

    @GetMapping("/api/loans/customer/{customerId}")
    List<LoanResponse> getLoansForCustomer(@PathVariable("customerId") Long customerId);
}
```

That's it. No `.retrieve()`, no manually building URIs, no manual JSON
parsing. Spring Cloud OpenFeign reads these annotations at startup and
**generates a real, working implementation of this interface for you**.
This is called a **declarative** style - you describe *what* the call looks
like, and the framework figures out *how* to actually make it happen.

Then, calling it from other code (see `LoanSummaryService`) looks exactly
like calling a normal local Java method:

```java
List<LoanResponse> loans = loanServiceClient.getLoansForCustomer(customerId);
```

There is no visible difference between this and calling a method on a class
you wrote yourself - but under the hood, it is making a real HTTP call to
`loan-service`. That is the whole point of OpenFeign, and the main thing to
notice while reading this module's code.

## Why does `@FeignClient` have a `url = "..."` here?

Normally, in a full microservices setup, Feign finds other services by
their logical **name** (like `"loan-service"`) using a service registry such
as **Eureka**. You would just write:

```java
@FeignClient(name = "loan-service")
```

and Feign would automatically figure out the real host and port to call.

This course has not introduced Eureka yet - that's coming in **Module 6
(Eureka Discovery)**. Until then, there is no registry to look services up
in, so we give Feign a hardcoded/static URL instead, read from
`application.yml`:

```yaml
loan-service:
  url: http://localhost:8084
```

Once Eureka is added later in the course, this `url` attribute and the
`loan-service.url` property can simply be deleted, and Feign will find
`loan-service` automatically just from its name.

## What happens if loan-service is down?

Try it yourself (see the "Try it" section below): stop `loan-service` and
call the loan-summary endpoint on `customer-service`. You will see an error
response, because the Feign client throws an exception when it cannot reach
`loan-service` (for example, a connection-refused error).

This module does **not** handle that gracefully on purpose. Proper failure
handling - retries, timeouts, and circuit breakers (so a slow or broken
`loan-service` doesn't also drag down `customer-service`) - is the entire
topic of **Module 3 (Timeout, Retry, Circuit Breaker)**. For now, just
notice that the failure happens, and keep the mental note: "this gets fixed
in the next module."

## The two services in this module

### loan-service (port 8084)

The "downstream" service - it doesn't call anyone else. It just holds a
small in-memory list of loans and exposes one endpoint:

- `GET /api/loans/customer/{customerId}` -> list of loans for that customer

Loan fields: `loanId`, `customerId`, `loanType` (`PERSONAL` / `AUTO` /
`MORTGAGE`), `principalAmount`, `interestRate`, `remainingBalance`.

### customer-service (port 8083)

The "upstream" service - it owns customer data, and calls `loan-service`
through the Feign client described above.

- `GET /api/customers/{id}` -> just the customer's own details
- `GET /api/customers/{id}/loan-summary` -> the customer's details **plus**
  their loans, fetched live from `loan-service`

Customer fields: `customerId`, `fullName`, `email`, `creditScore`.

In-memory sample customers (ids `1`, `2`, `3`) and loans line up so that:
- customer `1` has 2 loans (one `PERSONAL`, one `AUTO`)
- customer `2` has 1 loan (`MORTGAGE`)
- customer `3` has 0 loans (a good example of an empty-but-successful call)

## How to run both services

Each service is its own Spring Boot app - you run them in two separate
terminals.

From the repo root:

```bash
# Terminal 1: start loan-service first (it's the one being called)
mvn -pl 02-openfeign-basics/loan-service -am spring-boot:run

# Terminal 2: start customer-service
mvn -pl 02-openfeign-basics/customer-service -am spring-boot:run
```

Or, if you'd rather build once and run the jars:

```bash
mvn -f 02-openfeign-basics/pom.xml clean package -DskipTests

java -jar 02-openfeign-basics/loan-service/target/loan-service.jar
java -jar 02-openfeign-basics/customer-service/target/customer-service.jar
```

Wait until both apps print `Started ...Application` in their logs before
trying the curl commands below.

## Try it

With both services running:

```bash
# 1. Just loan-service, directly - list of loans for customer 1
curl http://localhost:8084/api/loans/customer/1

# 2. Just customer-service, directly - customer 1's own details (no Feign call happens here)
curl http://localhost:8083/api/customers/1

# 3. The interesting one: customer-service calls loan-service via Feign
#    and combines both responses into one.
curl http://localhost:8083/api/customers/1/loan-summary

# 4. Try customer 3, who has no loans - loans should be an empty list, not an error
curl http://localhost:8083/api/customers/3/loan-summary

# 5. Try an unknown customer id - expect a 404
curl -i http://localhost:8083/api/customers/999/loan-summary
```

**What to look for in #3:** the JSON response contains both `customer` and
`loans` in one payload, even though that data came from two totally
different Spring Boot applications running on two different ports. From the
outside, it looks seamless - and from `customer-service`'s own code, calling
`loan-service` looked just like calling a local Java method.

### See the failure mode from the "core teaching point" section

Stop `loan-service` (Ctrl+C in its terminal), keep `customer-service`
running, then try:

```bash
curl -i http://localhost:8083/api/customers/1/loan-summary
```

You should see an error (a 500-style response), because the Feign client
could not reach `loan-service`. This is expected and is not a bug - it is
exactly the gap that Module 3 will teach you how to close.

## Key files to read, in order

1. `customer-service/.../client/LoanServiceClient.java` - the Feign client
   interface itself, with detailed comments on what OpenFeign is.
2. `customer-service/.../service/LoanSummaryService.java` - shows the Feign
   client being called like a normal method.
3. `customer-service/.../controller/CustomerController.java` - the REST
   endpoints.
4. `loan-service/.../controller/LoanController.java` - notice it is a
   completely plain REST controller, with no Feign code at all.
