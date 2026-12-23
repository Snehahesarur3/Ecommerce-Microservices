package com.example.product.internal;

import com.example.product.common.ConflictException;
import com.example.product.common.NotFoundException;
import com.example.product.product.Product;
import com.example.product.product.ProductRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Service-to-service stock API, called by order-service via OpenFeign.
 * It lives under /internal, which the API Gateway does not route, so browsers can't call it.
 */
@RestController
@RequestMapping("/internal/products")
public class StockController {

    private final ProductRepository repository;

    public StockController(ProductRepository repository) {
        this.repository = repository;
    }

    @PostMapping("/{id}/reserve")
    @Transactional
    public StockReservation reserve(@PathVariable Long id, @Valid @RequestBody StockRequest request) {
        int updated = repository.reserveStock(id, request.quantity(), Instant.now());
        Product product = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Product not found: " + id));
        if (updated == 0) {
            throw new ConflictException("Not enough stock for " + product.getName()
                    + " (only " + product.getStockQuantity() + " left)");
        }
        return new StockReservation(product.getId(), product.getSku(), product.getName(), product.getPrice(),
                request.quantity(), product.getStockQuantity());
    }

    @PostMapping("/{id}/release")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void release(@PathVariable Long id, @Valid @RequestBody StockRequest request) {
        if (repository.releaseStock(id, request.quantity(), Instant.now()) == 0) {
            throw new NotFoundException("Product not found: " + id);
        }
    }

    public record StockRequest(@NotNull @Min(1) @Max(1000) Integer quantity) {
    }

    /** What order-service needs: the trusted price and name at the moment of ordering. */
    public record StockReservation(Long productId, String sku, String name, BigDecimal unitPrice,
                                   int quantity, int remainingStock) {
    }
}
