package com.example.product.product;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Page;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** API request/response shapes. The entity itself is never exposed directly. */
public final class ProductDtos {

    private ProductDtos() {
    }

    public record CreateProductRequest(
            @NotBlank @Size(max = 40) @Pattern(regexp = "[A-Z0-9-]+", message = "SKU: capital letters, digits and dashes only")
            String sku,
            @NotBlank @Size(max = 150) String name,
            @Size(max = 1000) String description,
            @NotBlank @Size(max = 60) String category,
            @NotNull @DecimalMin(value = "0.01") @Digits(integer = 10, fraction = 2) BigDecimal price,
            @NotNull @Min(0) Integer stockQuantity) {
    }

    public record UpdateProductRequest(
            @NotBlank @Size(max = 150) String name,
            @Size(max = 1000) String description,
            @NotBlank @Size(max = 60) String category,
            @NotNull @DecimalMin(value = "0.01") @Digits(integer = 10, fraction = 2) BigDecimal price,
            @NotNull @Min(0) Integer stockQuantity) {
    }

    public record ProductResponse(Long id, String sku, String name, String description, String category,
                                  BigDecimal price, int stockQuantity, boolean inStock,
                                  Instant createdAt, Instant updatedAt) {

        static ProductResponse from(Product p) {
            return new ProductResponse(p.getId(), p.getSku(), p.getName(), p.getDescription(), p.getCategory(),
                    p.getPrice(), p.getStockQuantity(), p.getStockQuantity() > 0, p.getCreatedAt(), p.getUpdatedAt());
        }
    }

    /** Stable JSON shape for paged results (instead of serializing Spring's Page directly). */
    public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

        static <T> PageResponse<T> from(Page<T> page) {
            return new PageResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                    page.getTotalElements(), page.getTotalPages());
        }
    }
}
