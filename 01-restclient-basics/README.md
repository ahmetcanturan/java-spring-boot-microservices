# Module 1: RestClient Basics

Welcome to the first module of this microservices learning path! This module
teaches the most basic building block of microservices: **one service calling
another service over HTTP**.

There is no service discovery, no config server, no gateway, and no
resilience library yet (retry, circuit breaker, etc). Those come in later
modules. Here we keep things as simple as possible so you can focus on
understanding one thing: **Spring's `RestClient`**.

## What this module teaches

We have two small, independent Spring Boot applications, pretending to be
part of a bank:

1. **account-service** (port `8081`)
   - Owns bank account data (owner name, balance, account type).
   - Has an endpoint that returns a "summary" for an account. To build that
     summary, it must go and fetch the account's cards from `card-service`.
     It does this using Spring's `RestClient` - a plain HTTP call over the
     network, exactly like a real microservice would talk to another one.

2. **card-service** (port `8082`)
   - Owns bank card data (masked card number, card type, status, and which
     account it belongs to).
   - Has one endpoint that returns all cards for a given account id.

So the flow for the "summary" endpoint looks like this:

```
You (curl) --> account-service (8081) --> card-service (8082)
                       |                          |
                  account data              card data
                       |                          |
                        \------- combined --------/
                                    |
                             AccountSummaryResponse
```

## What is RestClient?

`RestClient` is Spring's modern way (since Spring 6 / Spring Boot 3.2) to
make HTTP calls from Java code - for example, from one microservice to
another. It replaces the older `RestTemplate` class, which is still around
but is no longer being actively improved.

A basic RestClient call looks like this:

```java
Card[] cards = restClient
        .get()                                   // I want to do an HTTP GET
        .uri("/api/cards/account/{id}", "1")     // path to call
        .retrieve()                              // send the request
        .body(Card[].class);                     // turn JSON response into Java objects
```

- `baseUrl(...)` (set once, when you build the RestClient) is the address
  that every request starts with. In this module, account-service's
  RestClient has `baseUrl("http://localhost:8082")` - so every call made
  with it automatically goes to card-service.
- `.retrieve()` means: actually send the request now, and get ready to read
  the response.
- `.body(SomeType.class)` converts the JSON that comes back into a real Java
  object (or array/list) automatically, using Jackson under the hood.

You can see the full setup in:
- `account-service/src/main/java/com/bank/accountservice/config/RestClientConfig.java`
  (creates the `RestClient` bean)
- `account-service/src/main/java/com/bank/accountservice/client/CardServiceClient.java`
  (uses the `RestClient` to actually call card-service, including basic
  error handling)

### Why can a service-to-service call fail?

When one service calls another over the network, lots of things can go
wrong that never happen with a normal Java method call:

- The other service might be **down** (not started yet, crashed, restarting).
- There could be a **network problem** between the two services.
- The other service might respond, but with an **error status code** (like
  404 Not Found or 500 Internal Server Error).

In this module, `CardServiceClient` handles this in the simplest possible
way: if anything goes wrong, it catches the exception, logs a short warning,
and returns an empty list of cards - instead of crashing the whole request.

This is intentionally basic! We are **not** doing retries, timeouts, or
circuit breakers here. That is exactly what **module 03
(timeout-retry-circuitbreaker)** will teach you - the proper, production-
grade way to make these calls resilient. For now, just get comfortable with
the idea of one service calling another.

## How to run both services

You need two terminal windows/tabs open, one for each service.

### Option A: run with Maven (no packaging needed)

Terminal 1:
```bash
cd 01-restclient-basics/card-service
mvn spring-boot:run
```

Terminal 2:
```bash
cd 01-restclient-basics/account-service
mvn spring-boot:run
```

### Option B: build jars first, then run them

From the `01-restclient-basics` folder:
```bash
mvn clean package -DskipTests
```

Then, in two separate terminals:
```bash
java -jar card-service/target/card-service.jar
```
```bash
java -jar account-service/target/account-service.jar
```

Wait until you see a log line like `Started CardServiceApplication` and
`Started AccountServiceApplication` before trying the requests below.

> Tip: start **card-service first**, then **account-service**. It does not
> strictly matter for these examples (account-service only calls
> card-service when you hit the `/summary` endpoint), but it's a good habit.

## Things to try (curl commands)

List all accounts:
```bash
curl http://localhost:8081/api/accounts
```

Get one account:
```bash
curl http://localhost:8081/api/accounts/1
```

Get cards directly from card-service:
```bash
curl http://localhost:8082/api/cards/account/1
```

**The main event** - get the combined account summary (this is the call that
triggers account-service to call card-service internally):
```bash
curl http://localhost:8081/api/accounts/1/summary
```

You should get a JSON response that looks similar to this:
```json
{
  "account": {
    "accountId": "1",
    "ownerName": "Alice Johnson",
    "balance": 2500.00,
    "accountType": "CHECKING"
  },
  "cards": [
    { "cardNumber": "**** **** **** 1111", "cardType": "DEBIT", "status": "ACTIVE", "accountId": "1" },
    { "cardNumber": "**** **** **** 1112", "cardType": "CREDIT", "status": "ACTIVE", "accountId": "1" }
  ]
}
```

**What to look for:** notice that the `account` part and the `cards` part
came from two completely different Java applications, running on two
different ports, that don't share any code with each other. account-service
only knows the *shape* of the JSON that card-service sends back (see
`account-service`'s own local `Card` record) - that's all it needs to talk
to it over HTTP.

### Try the "no cards" case

Account `4` exists in account-service, but has **no cards** set up in
card-service:
```bash
curl http://localhost:8081/api/accounts/4/summary
```
You should get the account details back, with `"cards": []` (an empty
list) - this shows the happy path for "found the account, but the other
service had nothing to add."

### Try the "service is down" case

This is the most important experiment in this whole module!

1. Stop card-service (Ctrl+C in its terminal).
2. Keep account-service running.
3. Run the summary call again:
   ```bash
   curl http://localhost:8081/api/accounts/1/summary
   ```
4. You will still get a valid response back, with `"cards": []`, and you'll
   see a warning logged in account-service's terminal output, something
   like `Could not reach card-service for accountId=1: ...`.

This shows why calling another service is riskier than calling a normal
Java method - the other service might simply not be there! In this module
we handle that in the simplest way possible (return an empty list). Later,
in module 03, you'll learn better tools (retries, timeouts, circuit
breakers) for dealing with this properly.

### Try a "not found" account

```bash
curl -i http://localhost:8081/api/accounts/999
```
You should get an HTTP `404 Not Found` response, since account "999" does
not exist.

## Project layout

```
01-restclient-basics/
  pom.xml                     <- groups the two services together (packaging = pom)
  account-service/
    pom.xml
    src/main/java/com/bank/accountservice/
      AccountServiceApplication.java
      controller/AccountController.java
      service/AccountService.java
      client/CardServiceClient.java     <- uses RestClient to call card-service
      config/RestClientConfig.java      <- defines the RestClient bean
      model/Account.java, AccountType.java, Card.java, AccountSummaryResponse.java
    src/main/resources/application.yml  <- server.port = 8081
  card-service/
    pom.xml
    src/main/java/com/bank/cardservice/
      CardServiceApplication.java
      controller/CardController.java
      service/CardService.java
      model/Card.java, CardType.java, CardStatus.java
    src/main/resources/application.yml  <- server.port = 8082
```
