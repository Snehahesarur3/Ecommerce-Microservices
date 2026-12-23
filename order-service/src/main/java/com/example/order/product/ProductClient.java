package com.example.order.product;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.math.BigDecimal;

/**
 * OpenFeign client: Spring generates the HTTP calls from this interface.
 * name = "product-service" is resolved through Eureka and load-balanced; no URL or port is hard-coded.
 */
@FeignClient(name = "product-service", path = "/internal/products")
public interface ProductClient {

    @PostMapping("/{id}/reserve")
    StockReservation reserve(@PathVariable("id") Long productId, @RequestBody StockRequest request);

    @PostMapping("/{id}/release")
    void release(@PathVariable("id") Long productId, @RequestBody StockRequest request);

    record StockRequest(int quantity) {
    }

    record StockReservation(Long productId, String sku, String name, BigDecimal unitPrice,
                            int quantity, int remainingStock) {
    }
}
