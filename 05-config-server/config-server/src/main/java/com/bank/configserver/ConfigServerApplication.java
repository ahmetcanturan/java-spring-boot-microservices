package com.bank.configserver;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.config.server.EnableConfigServer;

// Main entry point for config-server.
//
// @EnableConfigServer is the one annotation that turns a normal, empty
// Spring Boot app into a full Spring Cloud Config Server. Once this is
// on, Spring Boot auto-configures a set of HTTP endpoints such as:
//
//   GET /{application}/{profile}
//   GET /{application}/{profile}/{label}
//
// For example, once this app is running, you can open a browser (or use
// curl) and visit:
//
//   http://localhost:8888/account-service/default
//   http://localhost:8888/account-service/dev
//
// and you will get back a JSON document describing the configuration
// for "account-service". This app never touches the account-service
// source code at all - it just reads .yml files that live in its own
// resources/config-repo folder (see application.yml in this module,
// and the files inside src/main/resources/config-repo) and serves
// their contents as JSON, merged in the right order (profile-specific
// values win over default values).
@SpringBootApplication
@EnableConfigServer
public class ConfigServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(ConfigServerApplication.class, args);
    }
}
