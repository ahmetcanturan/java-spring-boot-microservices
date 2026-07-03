package com.bank.eurekaserver;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

// Main entry point for eureka-server.
//
// @EnableEurekaServer is the one annotation that turns a normal, empty
// Spring Boot app into a full Eureka service registry. Once this app is
// running, other services (account-service, auth-service, api-gateway)
// can REGISTER with it and DISCOVER each other through it.
//
// Think of Eureka like a phone book for microservices:
//   - Each service calls in and says "hi, my name is X, and my
//     phone number (host:port) is Y". This is called REGISTERING.
//   - Any service can call the phone book and ask "what is the
//     current number for X?". This is called DISCOVERY / LOOKUP.
//
// Why does this matter? Without a phone book, every service would need
// to hardcode the exact host and port of every other service it talks
// to. That breaks the moment something moves (new machine, new port,
// scaled up to 3 copies for load). With Eureka, services only need to
// know EACH OTHER'S NAMES - Eureka handles the "where is it right now?"
// part. See api-gateway's application.yml for how it uses this via
// "lb://service-name" URIs.
//
// Once running, open http://localhost:8761 in a browser to see the
// Eureka dashboard - it lists every service currently registered.
@SpringBootApplication
@EnableEurekaServer
public class EurekaServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(EurekaServerApplication.class, args);
    }
}
