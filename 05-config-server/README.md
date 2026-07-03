# Module 5 - Spring Cloud Config Server (Centralized External Configuration)

## What you already know (modules 1-4)

In every module so far, each Spring Boot service kept its settings
(port number, feature flags, business values like an interest rate)
inside its OWN `application.yml`, sitting right next to its own code.
That's simple and works fine for a handful of services.

## The problem this module solves

Imagine a real bank with 50 microservices, and 10 of them need to know
the current savings interest rate, or whether a "new dashboard" feature
is turned on. If that value lives inside 10 separate `application.yml`
files:

- Changing the interest rate means editing 10 files.
- Then you have to rebuild AND redeploy all 10 services, just to
  change one number.
- It's very easy for the files to drift out of sync (one service still
  has the old rate, another has the new one).

**External configuration** means: the configuration does NOT live inside
each service's own jar/codebase. Instead, it lives somewhere central,
and services fetch it over the network (usually HTTP) when they start
up (and optionally, again later, on demand).

**Spring Cloud Config Server** is Spring's tool for this. It is a small
Spring Boot app whose only job is to serve configuration files over
HTTP, to whichever other service asks for them.

## What we built in this module

Two independent, small Spring Boot apps:

| App              | Port | Role                                                            |
|------------------|------|------------------------------------------------------------------|
| `config-server`   | 8888 | Serves config files over HTTP. The "source of truth".            |
| `account-service` | 8089 | A banking service that PULLS its config from config-server, instead of hardcoding it. It exposes a REST endpoint so you can see the values it received, and can be told to refresh its config live. |

### config-server

- Annotated with `@EnableConfigServer` on its main class - this one
  annotation is what turns a plain Spring Boot app into a Config
  Server.
- Configured (`config-server/src/main/resources/application.yml`) to
  use the **`native`** profile/backend, which means: "read config
  files from a local folder", instead of from a real Git repository.
  We use `native` here on purpose, so this first lesson does not
  require you to set up and learn Git repository hosting at the same
  time as learning what a Config Server even does. See "Going to
  production" below for how you'd switch this to Git later - it's a
  small change.
- The actual config files live in
  `config-server/src/main/resources/config-repo/`:
  - `account-service.yml` - default config for ANY profile of
    `account-service`: `bank.interest-rate: 2.5` and
    `bank.feature.new-dashboard-enabled: false`.
  - `account-service-dev.yml` - overrides just `bank.interest-rate` to
    `3.0`, and ONLY applies when `account-service` is run with the
    `dev` Spring profile active. This demonstrates per-environment
    overrides (e.g. dev/staging/prod might each want a different
    value), while everything not overridden still falls back to the
    default file.

Spring Cloud Config Server automatically exposes HTTP endpoints shaped
like `/{application-name}/{profile}`. You can literally `curl` these
endpoints directly - config-server does not know or care that
`account-service` is a real separate Spring Boot app; it just matches
the name in the URL to a file name and serves its contents as JSON.

### account-service (the config CLIENT)

- Its own `application.yml` is now very short. It does NOT contain
  `bank.interest-rate` or `bank.feature.new-dashboard-enabled` at all -
  only:
  ```yaml
  spring:
    application:
      name: account-service
    config:
      import: optional:configserver:http://localhost:8888
  ```
- `spring.config.import=optional:configserver:http://localhost:8888`
  tells Spring Boot: "before you finish starting up, fetch more
  configuration from this Config Server over HTTP, and merge it in as
  if it had always been part of your local config." The `optional:`
  prefix means the app will still start even if config-server is down
  or unreachable (handy while learning; in real critical systems you
  might drop `optional:` so the app refuses to start without its
  config).

  > **Note for anyone following older tutorials:** many older guides
  > use a separate `bootstrap.yml` (or `bootstrap.properties`) file for
  > this, loaded by a special "bootstrap context" that runs before the
  > normal Spring context. That mechanism still technically exists (via
  > an extra `spring-cloud-starter-bootstrap` dependency), but it is
  > legacy. Since Spring Boot 2.4 / Spring Cloud 2020.0, the modern,
  > recommended approach is exactly what we use here: one
  > `spring.config.import` line in the normal `application.yml`. No
  > `bootstrap.yml` needed.

- `BankConfigProperties`
  (`account-service/src/main/java/com/bank/accountservice/config/BankConfigProperties.java`)
  is a `@Component` holding `@Value("${bank.interest-rate}")` and
  `@Value("${bank.feature.new-dashboard-enabled}")` fields. It is also
  annotated `@RefreshScope`.

- **What is `@RefreshScope`, and what does `/actuator/refresh` do?**
  Normally, `@Value` fields are read exactly ONCE, when the bean is
  created at startup, and never re-read again - even if the underlying
  config changes. `@RefreshScope` wraps the bean in a special proxy
  that Spring Cloud can destroy and recreate on demand. When you call
  `POST /actuator/refresh`:
  1. account-service asks config-server for the latest config again.
  2. Any `@RefreshScope` beans are thrown away.
  3. Fresh instances are created, re-reading `@Value` from the new
     config.

  The result: you can change a value in the config repo and see it
  take effect in an ALREADY RUNNING service, with **no restart**. This
  is the single most important idea in this module.

- `ConfigController`
  (`account-service/src/main/java/com/bank/accountservice/controller/ConfigController.java`)
  exposes `GET /api/config/current`, returning the interest rate and
  feature flag values this instance currently holds - so you can watch
  them change live.

- `spring-boot-starter-actuator` is added as a dependency, and
  `management.endpoints.web.exposure.include=health,refresh` in
  `application.yml` exposes the `health` and `refresh` actuator
  endpoints over HTTP (by default, Boot only exposes `health`).

## Hands-on walkthrough

All commands assume you are in the `05-config-server` folder, and that
the whole repo has already been built once (see build note in the main
repo README/parent pom, or just run the command below).

### 0. Build everything

```bash
mvn -f /Users/ahmetcanturan/projects/java-learning/java-microservices/05-config-server/pom.xml clean package -DskipTests
```

### 1. Start config-server FIRST

```bash
java -jar /Users/ahmetcanturan/projects/java-learning/java-microservices/05-config-server/config-server/target/config-server.jar
```

Wait until you see it's up on port 8888.

### 2. Curl config-server DIRECTLY - see the raw config it serves

```bash
curl http://localhost:8888/account-service/default
```

You should see a JSON document with a `propertySources` array
containing `bank.interest-rate: 2.5` and
`bank.feature.new-dashboard-enabled: false`.

Now look at the `dev` profile instead:

```bash
curl http://localhost:8888/account-service/dev
```

Notice `bank.interest-rate` is now `3.0` (from
`account-service-dev.yml`), while `bank.feature.new-dashboard-enabled`
is still `false` (inherited from the default `account-service.yml`,
since `-dev.yml` never mentions it).

### 3. Start account-service

In a new terminal:

```bash
java -jar /Users/ahmetcanturan/projects/java-learning/java-microservices/05-config-server/account-service/target/account-service.jar
```

Watch the startup logs - you should see a line mentioning it fetched
config from `http://localhost:8888`.

### 4. Curl account-service - see it using the EXTERNALLY-supplied values

```bash
curl http://localhost:8089/api/config/current
```

Expected response (approximately):

```json
{
  "source": "these values came from config-server (http://localhost:8888), not from this service's own application.yml",
  "interestRate": 2.5,
  "newDashboardEnabled": false
}
```

These numbers are NOT in account-service's own `application.yml` -
they came over HTTP from config-server.

### 5. Change the config WITHOUT touching account-service

Edit
`05-config-server/config-server/src/main/resources/config-repo/account-service.yml`
and change:

```yaml
bank:
  interest-rate: 2.5
```

to, for example:

```yaml
bank:
  interest-rate: 4.25
```

Then **restart ONLY config-server** (stop it with Ctrl+C, rebuild, and
start it again - since we used the `native`/classpath backend, the jar
needs rebuilding to pick up the edited file; if you instead point
`search-locations` at a real filesystem folder outside the jar, e.g.
`file:///Users/you/config-repo`, you would not even need to rebuild,
just restart):

```bash
mvn -f /Users/ahmetcanturan/projects/java-learning/java-microservices/05-config-server/config-server/pom.xml clean package -DskipTests
java -jar /Users/ahmetcanturan/projects/java-learning/java-microservices/05-config-server/config-server/target/config-server.jar
```

Do **NOT** restart or touch account-service. Leave it running.

### 6. Tell the ALREADY-RUNNING account-service to refresh its config

```bash
curl -X POST http://localhost:8089/actuator/refresh
```

This returns a JSON array of the property names that changed, e.g.
`["bank.interest-rate"]`.

### 7. Curl account-service again - see the NEW value, with no restart

```bash
curl http://localhost:8089/api/config/current
```

```json
{
  "source": "these values came from config-server (http://localhost:8888), not from this service's own application.yml",
  "interestRate": 4.25,
  "newDashboardEnabled": false
}
```

account-service picked up the new interest rate while it kept running
the entire time - no restart, no redeploy. That's the whole point of
external configuration plus `@RefreshScope`.

## Going to production: swapping `native` for a real Git repo

We used the `native` backend here (files read from the local
classpath) purely to keep this first lesson simple. In real companies,
Spring Cloud Config Server is almost always backed by a **real Git
repository** instead (GitHub, GitLab, a private internal Git server,
etc.), so:

- Config changes go through the same pull-request / code review
  process as application code.
- You get a full history and can roll back a bad config change.
- Multiple environments can be modeled as Git branches or folders.

Switching is just a config-server-side property change - the client
(account-service) does not change AT ALL, because it only ever talks
to config-server over HTTP; it never knows or cares where config-server
itself gets its files from.

In `config-server/src/main/resources/application.yml`, you would
replace:

```yaml
spring:
  profiles:
    active: native
  cloud:
    config:
      server:
        native:
          search-locations: classpath:/config-repo
```

with something like:

```yaml
spring:
  cloud:
    config:
      server:
        git:
          uri: https://github.com/your-org/your-config-repo.git
          default-label: main
          # optionally: username / password (or an SSH key) for private repos
```

That's it - remove the `native` profile bits, add a `git` section
pointing at your repository, and config-server will clone/pull from it
instead of reading local files, while still serving the exact same
`/{application}/{profile}` HTTP endpoints to every client.
