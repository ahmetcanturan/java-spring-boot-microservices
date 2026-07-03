# Module 4: Event-Driven Architecture with RabbitMQ

In modules 01-03 you learned **synchronous, request/response** communication:
service A calls service B over HTTP and waits (blocks) until B answers - with
timeouts, retries, and circuit breakers layered on top to handle B being slow
or unavailable.

This module introduces a completely different style: **asynchronous,
event-driven** communication using [RabbitMQ](https://www.rabbitmq.com/) and
[Spring AMQP](https://spring.io/projects/spring-amqp).

Banking story used in this module: whenever money is debited from an
account, **Account Service** publishes an event describing that fact.
**Notification Service** listens for that event and sends the customer a
notification (simulated here as a log line: `"Sending SMS to customer..."`).
Account Service has no idea Notification Service even exists.

---

## 1. What is Event-Driven Architecture (vs request/response)?

**Request/response (modules 01-03):**
```
Service A  ---HTTP request--->  Service B
Service A  <--HTTP response---  Service B
```
Service A is *blocked* until Service B replies (or the call times out). The
two services must both be up and reachable *at the exact same moment* for
this to work. If Service B is slow, Service A is slow too.

**Event-driven (this module):**
```
Account Service --publishes--> RabbitMQ --delivers--> Notification Service
       (fire and forget)                          (whenever it's ready)
```
Account Service publishes a message describing "a debit just happened" to
RabbitMQ, and immediately moves on with its own work - it does **not** wait
for Notification Service to do anything. RabbitMQ holds onto the message
safely. Notification Service consumes it whenever it's ready - a millisecond
later, or (if it was temporarily down) minutes later once it comes back up.
The two services are **decoupled in time**: neither has to be up at the same
instant as the other for the system to keep working correctly.

This trade-off is powerful for things like notifications, analytics,
auditing, and workflows across many services - but it does mean you give up
the immediate "did it work?" answer you get from a synchronous call. That's
why understanding retry and dead-letter patterns (below) matters so much for
event-driven systems.

## 2. What is a Publisher?

A **publisher** is any piece of code that sends ("publishes") a message to a
message broker (here, RabbitMQ), describing something that already
happened - an *event*. In this module, `account-service`'s `AccountService`
class is the publisher: after debiting an account, it builds an
`AccountDebitedEvent` and calls:

```java
rabbitTemplate.convertAndSend(exchange, routingKey, event);
```

Key vocabulary used inside `RabbitMQConfig.java` (read the comments there for
the full explanation):
- **Exchange** - the "sorting room" a publisher sends messages to. It
  decides which queue(s) should get a copy, based on the routing key.
- **Routing key** - a short label attached to the message (e.g.
  `account.debited`) that the exchange uses to decide where to route it.
- **Queue** - where messages actually wait until a consumer picks them up.
- **Binding** - the rule connecting an exchange to a queue via a routing key.

We use a **topic exchange** named `bank.exchange`, a queue named
`account.debited.queue`, and the routing key `account.debited`.

We also configure a **JSON message converter**
(`Jackson2JsonMessageConverter`) instead of relying on Java's built-in
serialization. Java serialization only works if the reader is *also* a Java
program with the exact same class definition - a bad fit for microservices,
where other services (maybe written in Python, Node.js, Go, ...) might need
to read the same messages. JSON is plain text that virtually any language
can parse, and you can even read it directly in the RabbitMQ Management UI.

## 3. What is a Consumer?

A **consumer** is code that listens for messages arriving on a queue and
reacts to them. In this module, `notification-service`'s
`AccountDebitedListener` class is the consumer:

```java
@RabbitListener(queues = RabbitMQConfig.ACCOUNT_DEBITED_QUEUE)
public void handleAccountDebited(AccountDebitedEvent event) {
    ...
}
```

Spring AMQP automatically calls this method whenever a new message shows up
on `account.debited.queue`, converting the JSON message body back into an
`AccountDebitedEvent` object for you.

Notice that `notification-service` **also** declares `bank.exchange`,
`account.debited.queue`, and the binding between them, even though
`account-service` already declares the same things. This is intentional and
safe: RabbitMQ's "declare" operations are **idempotent** - declaring
something that already exists with the same settings is a harmless no-op.
It's a common real-world pattern for both a publisher and every consumer to
independently declare the topology they depend on, so the system works
correctly no matter which service happens to start first.

## 4. What is a Dead Letter Queue (DLQ)?

Sometimes a message just **cannot** be processed successfully, no matter how
many times you retry it - a "poison message" (bad data, a bug, whatever). If
you retried forever, that message could block the whole queue or spin your
CPU in an infinite loop; if you just discarded it, you'd silently lose a
record of a real customer transaction.

A **Dead Letter Queue** is the solution: a separate "parking lot" queue
where messages go once they've failed enough times that we've given up
retrying automatically. A human (or a separate tool) can inspect
`account.debited.dlq` later, work out what went wrong, and decide whether to
fix-and-replay the message or discard it deliberately. **Nothing is ever
silently lost.**

In this module:
- `bank.dlx` is a dedicated dead-letter exchange.
- `account.debited.dlq` is the queue where permanently-failed messages land.
- A `RepublishMessageRecoverer` bean (see `notification-service`'s
  `RabbitMQConfig`) is wired up so that once Spring's built-in retry gives
  up on a message, it gets **published to the DLQ** instead of being
  discarded or endlessly requeued.

## 5. What is a Retry Queue (and how is it different from "just retrying")?

There are actually **two different kinds of retry** in this module - they
solve different problems and it's important to understand both:

**a) Spring AMQP's built-in listener retry (in-process)**
Configured in `notification-service`'s `application.yml` under
`spring.rabbitmq.listener.simple.retry`. When the listener method throws an
exception, Spring's listener container catches it and calls the **same**
listener method again with the **same** message - all within the current
consumer thread/JVM, with a short in-memory delay between attempts (we
configured: 3 attempts total, starting at 1 second, doubling each time).
This is great for quick, transient errors, but if `notification-service`
crashes or restarts mid-retry, that in-memory retry state is lost.

**b) The Retry Queue pattern (TTL + Dead-Letter-Exchange, broker-based)**
This is a classic RabbitMQ trick, separate from Spring Retry, and it's why
the learning goals for this module list "Retry Queue" as its own topic. We
declare a queue, `account.debited.retry.queue`, with two special arguments:
- `x-message-ttl: 5000` - a message sitting in this queue "expires" after 5
  seconds.
- `x-dead-letter-exchange: bank.exchange` (with the original routing key) -
  once a message expires, RabbitMQ automatically re-publishes it back to our
  **main** exchange, which routes it straight back into
  `account.debited.queue` for another attempt - as if it were a brand new
  message.

The crucial difference: this retry lives **inside RabbitMQ itself**, not in
`notification-service`'s memory. Even if `notification-service` crashes,
gets redeployed, or is down for a while, the message just waits safely in
the broker and comes back automatically once its TTL passes. That's why
this pattern is often called a "poor man's delayed retry" - it survives
consumer restarts, which in-process Spring Retry cannot do.

In this module both mechanisms are wired up so you can see and think about
each independently: Spring Retry handles the first few *quick* automatic
retries, and the standalone retry queue topology is available for you to
route messages into and watch the delayed TTL-based redelivery for
yourself (see the hands-on walkthrough below).

---

## Hands-on walkthrough

### 1. Start RabbitMQ

From the **repo root** (`java-microservices/`), not from this folder:

```bash
docker compose up rabbitmq
```

Wait until the logs say RabbitMQ has started (`Server startup complete`).

### 2. Open the RabbitMQ Management UI

Visit **http://localhost:15672** in your browser and log in with:
- username: `guest`
- password: `guest`

Click the **Queues** tab. Once both services below have started, you should
see `account.debited.queue`, `account.debited.retry.queue`, and
`account.debited.dlq` listed there. Keep this tab open and refresh it as you
go through the steps below - **watching message counts move between queues
in real time is the best way to understand this module**, and is strongly
recommended alongside reading the logs.

### 3. Build and start both services

From this folder (`04-event-driven-rabbitmq/`):

```bash
mvn clean package -DskipTests
```

Then, in two separate terminals:

```bash
# Terminal 1
java -jar account-service/target/account-service.jar

# Terminal 2
java -jar notification-service/target/notification-service.jar
```

(Or run each `...Application` class from your IDE.)

- `account-service` listens on **http://localhost:8087**
- `notification-service` listens on **http://localhost:8088** (it has no
  REST endpoints of its own in this module - it only consumes from
  RabbitMQ - but it needs to be running to process events)

### 4. Send a normal debit and watch the simulated SMS

```bash
curl -X POST http://localhost:8087/api/accounts/acc-123/debit \
  -H "Content-Type: application/json" \
  -d '{"amount": 100.00}'
```

You should see, almost instantly, in the `account-service` logs that it
debited the account and published an event, and in the `notification-service`
logs something like:

```
Received AccountDebitedEvent: AccountDebitedEvent[eventId=..., accountId=acc-123, amount=100.00, newBalance=900.00, ...]
Sending SMS: Your account acc-123 was debited by 100.00, new balance 900.00
```

In the Management UI, you'll briefly see the message count on
`account.debited.queue` tick up then back down to 0, since it was consumed
successfully right away.

### 5. Trigger the "poison message" to test retry and DLQ

Send a debit with the special amount **666** - our memorable, intentional
"please simulate a failure" trigger (see the comment in
`AccountDebitedListener.java`):

```bash
curl -X POST http://localhost:8087/api/accounts/acc-999/debit \
  -H "Content-Type: application/json" \
  -d '{"amount": 666}'
```

Watch the `notification-service` logs. You should see:

```
Received AccountDebitedEvent: ...amount=666...
Simulating a notification failure for event ... (amount = 666, our poison-message trigger)
```

...repeated **3 times total** (our configured `max-attempts: 3`), with
growing pauses in between (1s, then 2s) thanks to
`spring.rabbitmq.listener.simple.retry` in `application.yml` - this is
Spring's in-process retry redelivering the *same* message.

After the 3rd failed attempt, our `RepublishMessageRecoverer` bean kicks in
and republishes the message to the dead-letter exchange. Refresh the
Management UI's Queues tab: you should now see **1 message sitting in
`account.debited.dlq`**, waiting for a human to look at it. Click into that
queue and use "Get Message(s)" in the UI to inspect the actual JSON payload
that failed - a great way to see there is a full audit trail, nothing was
silently lost.

### 6. Explore the retry queue (TTL + DLX) yourself

The `account.debited.retry.queue` is set up with a 5 second TTL and a
dead-letter-exchange pointing back at `bank.exchange`. You can watch this
mechanism directly in the Management UI:
1. Go to the **Queues** tab, click into `account.debited.retry.queue`, then
   open **Publish message**.
2. Publish a small JSON body to it directly (routing key doesn't matter here
   since you're publishing straight into the queue).
3. Watch the "Ready" message count go to 1, then - after about 5 seconds -
   drop back to 0 as RabbitMQ automatically dead-letters (re-publishes) it
   back to `bank.exchange` with routing key `account.debited`, landing it in
   `account.debited.queue` again. If `notification-service` is running,
   you'll see it get consumed (and logged) again, exactly as if it were a
   fresh message - demonstrating that this delay/retry survives entirely
   inside the broker, independent of the consumer's process lifecycle.

### Summary of the full flow for a poison message

```
account.debited.queue
   -> (fails) -> Spring Retry redelivers in-process, 3 attempts, 1s/2s backoff
   -> (still fails after max attempts) -> RepublishMessageRecoverer
   -> account.debited.dlq   (parked for a human to inspect)
```

```
account.debited.retry.queue  (the separate, broker-based delay mechanism)
   -> message sits for 5s (x-message-ttl)
   -> automatically dead-lettered back to bank.exchange (x-dead-letter-exchange)
   -> account.debited.queue   (redelivered as if brand new, survives consumer restarts)
```

---

## What's in this module

```
04-event-driven-rabbitmq/
|- pom.xml                    (parent pom for this module, packaging=pom)
|- account-service/            (PUBLISHER, port 8087)
|  |- pom.xml
|  `- src/main/java/com/bank/accountservice/
|     |- AccountServiceApplication.java
|     |- config/RabbitMQConfig.java      (exchange, queue, binding, JSON converter)
|     |- controller/AccountController.java (POST /api/accounts/{id}/debit)
|     |- service/AccountService.java      (debits balance + publishes event)
|     |- event/AccountDebitedEvent.java
|     `- dto/DebitRequest.java, DebitResponse.java
`- notification-service/       (CONSUMER, port 8088)
   |- pom.xml
   `- src/main/java/com/bank/notificationservice/
      |- NotificationServiceApplication.java
      |- config/RabbitMQConfig.java   (main topology + DLQ + retry queue + RepublishMessageRecoverer)
      |- listener/AccountDebitedListener.java  (@RabbitListener + poison-message trick)
      `- event/AccountDebitedEvent.java
```

Both services are 100% independent Spring Boot applications - each has its
own `pom.xml` inheriting from the repo's root parent `pom.xml`, and neither
depends on the other's code. The only thing connecting them is RabbitMQ and
the agreed-upon JSON shape of `AccountDebitedEvent`.
