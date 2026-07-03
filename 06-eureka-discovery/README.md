# Module 6 - Eureka Service Discovery

This module teaches **Service Discovery** using **Netflix Eureka**, the
next enterprise topic after Config Server (module 5). It reuses the
familiar "customer-service calls loan-service" pair from module 2
(`02-openfeign-basics`), but removes the hardcoded URL that module 2
relied on.

If you have not gone through module 2 yet, it is worth a quick look
first - this module assumes you already know what OpenFeign is and
just adds Eureka on top of it.

---

## The problem: hardcoded URLs don't survive the real world

In module 2, `customer-service` called `loan-service` like this:

```java
@FeignClient(name = "loan-service", url = "http://localhost:8084")
```

That `url` attribute is a **hardcoded address**. It works fine as long
as:
- there is exactly **one** copy of loan-service,
- it never moves to a different machine or port,
- it is always running.

Real systems break all three of those assumptions constantly:
- You scale up and run **multiple copies** of a service for more
  capacity.
- Services get redeployed onto **different machines/containers** with
  different IP addresses.
- Instances **crash** and get replaced by new ones.
- You want to add/remove instances **while the system keeps running**
  (no code changes, no redeploys of the caller).

A hardcoded URL simply cannot track any of that. **Service Discovery**
solves this with a **registry**: a well-known place where every service
announces "I'm alive, my name is X, here's my address right now," and
where callers ask "where is X right now?" instead of assuming they
already know.

---

## What is a Eureka Server?

Think of Eureka Server like a **phone book / directory for services**.

- Services **register** with it when they start up ("add my entry to
  the phone book").
- Services send periodic **heartbeats** to prove they are still alive
  (like renewing a listing). If heartbeats stop, Eureka eventually
  removes that entry, so nobody gets sent to a dead address.
- Other services **look up a name** in the phone book to find out which
  addresses currently answer to it.

In this module, `eureka-server` is its own tiny Spring Boot app (module
`eureka-server`), running on port **8761**, with nothing but
`@EnableEurekaServer` turning it into a full registry. Once it's
running, open your browser at:

```
http://localhost:8761
```

...and you get a visual **dashboard** listing every service currently
registered, how many instances of each, and their status. This is the
best way to *see* discovery working instead of just reading about it.

---

## What is a Eureka Client?

Any service that wants to be found (or wants to find others) includes
the `spring-cloud-starter-netflix-eureka-client` dependency. That
single dependency is enough - Spring Boot auto-configuration:

1. **Registers** the service with Eureka on startup, under the logical
   name from `spring.application.name` (e.g. `loan-service`).
2. Sends regular **heartbeats** so Eureka knows it's still alive.
3. Lets the service **look up** other registered services by name (this
   is what powers our Feign client in `customer-service`).

In this module, both `loan-service` and `customer-service` are Eureka
clients.

---

## What is Client-Side Load Balancing?

We are going to run **TWO instances** of `loan-service` - one on port
`8090`, one on port `8091` - both registered under the exact same name,
`loan-service`. Eureka doesn't just return one address for that name;
it returns **every currently healthy instance**.

Something then has to decide *which one* handles each individual
request. That's the job of **Spring Cloud LoadBalancer**. It sits
between our Feign client and the actual HTTP call, and for every
request it picks one instance from the list Eureka gave it (by
default, round-robin - taking turns). This is called **client-side**
load balancing because the decision is made *inside the calling
service* (`customer-service`), using data it got from Eureka - there is
no separate load-balancer server/process sitting in between, like an
NGINX box would be.

Spring Cloud LoadBalancer doesn't need any code or extra dependency
from us - it activates automatically as soon as both the Eureka client
and OpenFeign are on the classpath together.

---

## Connecting back to module 2

| | Module 2 (`02-openfeign-basics`) | Module 6 (this module) |
|---|---|---|
| `@FeignClient` | `@FeignClient(name = "loan-service", url = "http://localhost:8084")` | `@FeignClient(name = "loan-service")` |
| How loan-service is found | Hardcoded URL, baked into code | Looked up by name in Eureka, every call |
| Number of loan-service instances | Exactly 1, must exist at that exact address | Any number; we run 2 here |
| What happens if loan-service moves port | customer-service breaks until code is edited and redeployed | Nothing breaks - Eureka just reflects the new address |

Removing the `url` attribute is the entire lesson of this module. Once
it's gone, Eureka + Spring Cloud LoadBalancer take over the job that
the hardcoded URL used to do, and they do it continuously, for as many
instances as actually exist right now.

---

## The three applications in this module

| App | Port(s) | Role |
|---|---|---|
| `eureka-server` | 8761 | The registry / "phone book". Standalone, does not register itself. |
| `loan-service` | 8090 (default) and 8091 (second instance) | Registers as `loan-service`; owns loan data; returns `servedByPort` in every response. |
| `customer-service` | 8092 | Registers as `customer-service`; calls `loan-service` by name via Feign + Eureka + LoadBalancer. |

---

## Hands-on walkthrough

Run each command below from the repository root
(`/Users/ahmetcanturan/projects/java-learning/java-microservices`),
in a **separate terminal tab/window** per app, since each one is a
long-running server. Build once first if you haven't already:

```bash
mvn -f 06-eureka-discovery/pom.xml clean package -DskipTests
```

### Step 1 - Start eureka-server and open the dashboard

```bash
mvn -f 06-eureka-discovery/eureka-server/pom.xml spring-boot:run
```

Wait for it to finish starting (look for "Started EurekaServerApplication"
in the logs), then open in your browser:

```
http://localhost:8761
```

You should see the Eureka dashboard. Under "Instances currently
registered with Eureka" it will be **empty** for now - that's expected,
nothing has registered yet.

### Step 2 - Start the FIRST loan-service instance (port 8090)

In a new terminal tab:

```bash
mvn -f 06-eureka-discovery/loan-service/pom.xml spring-boot:run
```

This uses the default port from `application.yml`, which is `8090`.
Watch the logs for a line mentioning registration with Eureka
(something like `DiscoveryClient_LOAN-SERVICE/...: registering service...`).

Refresh `http://localhost:8761` - you should now see **LOAN-SERVICE**
listed with 1 instance, `localhost:loan-service:8090`.

### Step 3 - Start a SECOND loan-service instance (port 8091)

In another new terminal tab, run the **exact same application** again,
but override the port on the command line:

```bash
mvn -f 06-eureka-discovery/loan-service/pom.xml spring-boot:run -Dspring-boot.run.arguments=--server.port=8091
```

(Equivalent alternative using an environment variable instead, if you
prefer: `SERVER_PORT=8091 mvn -f 06-eureka-discovery/loan-service/pom.xml spring-boot:run`.)

Refresh `http://localhost:8761` again. You should now see
**LOAN-SERVICE** with **2 instances**:
- `localhost:loan-service:8090`
- `localhost:loan-service:8091`

Same logical name, two separate running processes. This is exactly
what makes load balancing across them possible.

### Step 4 - Start customer-service

In another new terminal tab:

```bash
mvn -f 06-eureka-discovery/customer-service/pom.xml spring-boot:run
```

Refresh `http://localhost:8761` once more - you should now also see
**CUSTOMER-SERVICE** with 1 instance, on port 8092.

### Step 5 - See the load balancing in action

First, try the normal combined endpoint a couple of times and notice
`servedByPort` inside the loans:

```bash
curl http://localhost:8092/api/customers/1/loan-summary
```

Now use the repeat helper endpoint, which calls loan-service 6 times in
a row for you and reports every port that answered:

```bash
curl "http://localhost:8092/api/customers/1/loan-summary/repeat?times=6"
```

Expected output - a list alternating between `8090` and `8091`, for
example:

```json
[8090, 8091, 8090, 8091, 8090, 8091]
```

Seeing **both port numbers** appear, without customer-service ever
being told either address directly, is the proof: Eureka told Feign
"here are 2 instances of loan-service," and Spring Cloud LoadBalancer
spread the 6 calls across both of them automatically.

---

## Quick endpoint reference

**eureka-server**
- Dashboard: `GET http://localhost:8761`

**loan-service** (run on 8090 and again on 8091)
- `GET http://localhost:8090/api/loans/customer/{customerId}`
- `GET http://localhost:8091/api/loans/customer/{customerId}`
  (calling the instances directly like this is only for your own
  testing/curiosity - customer-service never hardcodes either address)

**customer-service** (port 8092)
- `GET http://localhost:8092/api/customers/{id}/loan-summary`
- `GET http://localhost:8092/api/customers/{id}/loan-summary/repeat?times=6`

Try customer id `1` (has 2 loans) or `2` (has 1 loan).

---

## What to try next

- Stop one of the two loan-service instances (Ctrl+C in its terminal)
  and call the `repeat` endpoint again. After Eureka notices the
  instance is gone (may take a little while due to heartbeat timing),
  every response should come from the one remaining port - with **zero
  code changes** anywhere.
- Start a *third* loan-service instance on yet another port (e.g.
  `8092` is taken by customer-service, try `8093`) and watch the
  dashboard and the `repeat` endpoint reflect 3 instances instead of 2.
