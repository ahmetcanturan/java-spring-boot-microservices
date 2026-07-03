package com.bank.loanservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main class that starts the loan-service Spring Boot application.
 *
 * loan-service is the "downstream" service in this module, exactly like
 * in module 2 - it just stores some loans in memory and answers
 * questions about them. It does not call any other service.
 *
 * NOTE: there is no special annotation needed here to become a Eureka
 * CLIENT. Just having the spring-cloud-starter-netflix-eureka-client
 * dependency on the classpath (see pom.xml) is enough - Spring Boot
 * auto-configuration detects it and registers this app with Eureka on
 * startup automatically, using the address from application.yml
 * (eureka.client.service-url.defaultZone) and the name
 * (spring.application.name = loan-service).
 *
 * Remember: we will run TWO copies of this exact same jar, one with
 * --server.port=8090 (the default) and one with --server.port=8091.
 * Both will register themselves under the same name "loan-service" -
 * see the module README for the exact commands.
 */
@SpringBootApplication
public class LoanServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(LoanServiceApplication.class, args);
    }
}
