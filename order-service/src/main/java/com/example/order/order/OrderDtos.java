package com.example.order.order;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class OrderDtos {

    private OrderDtos() {
    }

    /** The client sends only product ids and quantities. Prices always come from product-service. */
    public record PlaceOrderRequest(@NotEmpty @Size(max = 20) List<@Valid Line> items) {
    }

    public record Line(@NotNull Long productId, @NotNull @Min(1) @Max(10) Integer quantity) {
    }

    public record OrderResponse(Long id, OrderStatus status, BigDecimal totalAmount, int itemCount,
                                List<ItemResponse> items, Instant createdAt) {

        static OrderResponse from(Order o) {
            List<ItemResponse> items = o.getItems().stream().map(ItemResponse::from).toList();
            int count = items.stream().mapToInt(ItemResponse::quantity).sum();
            return new OrderResponse(o.getId(), o.getStatus(), o.getTotalAmount(), count, items, o.getCreatedAt());
        }
    }

    public record ItemResponse(Long productId, String sku, String name, BigDecimal unitPrice,
                               int quantity, BigDecimal lineTotal) {

        static ItemResponse from(OrderItem i) {
            return new ItemResponse(i.getProductId(), i.getProductSku(), i.getProductName(), i.getUnitPrice(),
                    i.getQuantity(), i.getLineTotal());
        }
    }
}
