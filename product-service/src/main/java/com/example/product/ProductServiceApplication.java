package com.example.product;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.TimeZone;

@SpringBootApplication
public class ProductServiceApplication {

    public static void main(String[] args) {
        // Run in UTC. (Windows reports India as "Asia/Calcutta", which PostgreSQL 17 rejects.)
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        SpringApplication.run(ProductServiceApplication.class, args);
    }
}
