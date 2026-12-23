package com.example.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * The only service clients talk to. It looks at the request path and forwards it:
 *   /api/products/** -> product-service   (later: users, orders, payments)
 * Routes use lb://service-name, so the gateway asks Eureka for a live instance
 * and load-balances across instances if you run more than one.
 * Later steps add JWT validation and rate limiting here, in one place.
 */
@SpringBootApplication
public class ApiGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }
}
