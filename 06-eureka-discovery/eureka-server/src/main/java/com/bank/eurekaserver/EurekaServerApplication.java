package com.bank.eurekaserver;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

/**
 * Main class that starts the Eureka Server application.
 *
 * WHAT IS SERVICE DISCOVERY?
 * In earlier modules (1 and 2), customer-service found loan-service using
 * a hardcoded address, like "http://localhost:8084". That works only as
 * long as loan-service never moves and there is always exactly one copy
 * of it. In a real system, services:
 *   - get restarted on different ports or machines
 *   - get scaled up (more copies added) or down (copies removed)
 *   - can crash and be replaced by new instances
 *
 * A hardcoded URL cannot keep up with any of that. Service Discovery
 * solves this with a REGISTRY: a well-known place where every service
 * announces "I'm alive, my name is X, here's my address" - and where
 * callers can ask "where is service X right now?" instead of assuming
 * they already know the answer.
 *
 * WHAT IS EUREKA SERVER?
 * Eureka Server (this application) IS that registry. Think of it like a
 * phone book / directory for services:
 *   - Services "register" with it when they start up (they add their
 *     entry to the phone book).
 *   - Services send regular "heartbeats" to prove they are still alive
 *     (like renewing a listing). If heartbeats stop, Eureka eventually
 *     removes that instance, so callers stop being sent to a dead
 *     address.
 *   - Other services "look up" a name in the phone book to find out
 *     which addresses currently answer to it.
 *
 * The @EnableEurekaServer annotation below is what turns this plain
 * Spring Boot application into a full Eureka registry. Once running,
 * you can open a visual dashboard in your browser at:
 *
 *     http://localhost:8761
 *
 * The dashboard shows every service that is currently registered, how
 * many instances of each are running, and their status. This is a great
 * way to SEE service discovery working instead of just reading about it.
 */
@SpringBootApplication
@EnableEurekaServer
public class EurekaServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(EurekaServerApplication.class, args);
    }
}
