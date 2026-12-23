package com.example.order.order;

import com.example.order.common.ConflictException;
import com.example.order.common.NotFoundException;
import com.example.order.common.ServiceUnavailableException;
import com.example.order.order.OrderDtos.Line;
import com.example.order.order.OrderDtos.OrderResponse;
import com.example.order.order.OrderDtos.PlaceOrderRequest;
import com.example.order.product.ProductClient;
import com.example.order.product.ProductClient.StockRequest;
import com.example.order.product.ProductClient.StockReservation;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Placing an order spans two services and two databases, so there is no single transaction.
 * Instead:
 *   1. reserve stock for each line in product-service (each call is atomic there)
 *   2. save the order in order_db
 *   3. if anything fails, COMPENSATE: release every reservation already made
 * This is the core idea of the saga pattern; Step 4 extends it with payment over Kafka.
 */
@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);
    private static final Pattern DETAIL = Pattern.compile("\"detail\"\\s*:\\s*\"([^\"]*)\"");

    private final OrderRepository orders;
    private final ProductClient products;
    private final TransactionTemplate tx;

    public OrderService(OrderRepository orders, ProductClient products, TransactionTemplate tx) {
        this.orders = orders;
        this.products = products;
        this.tx = tx;
    }

    public OrderResponse placeOrder(Long userId, String userEmail, PlaceOrderRequest request) {
        // Merge duplicate lines for the same product
        Map<Long, Integer> quantities = new LinkedHashMap<>();
        for (Line line : request.items()) {
            quantities.merge(line.productId(), line.quantity(), Integer::sum);
        }

        List<StockReservation> reserved = new ArrayList<>();
        try {
            for (Map.Entry<Long, Integer> entry : quantities.entrySet()) {
                reserved.add(reserve(entry.getKey(), entry.getValue()));
            }
            return tx.execute(status -> {
                Order order = new Order(userId, userEmail);
                reserved.forEach(r -> order.addItem(
                        new OrderItem(r.productId(), r.sku(), r.name(), r.unitPrice(), r.quantity())));
                return OrderResponse.from(orders.save(order));
            });
        } catch (RuntimeException e) {
            releaseAll(reserved);   // compensation
            throw e;
        }
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> myOrders(Long userId) {
        return orders.findByUserIdOrderByCreatedAtDesc(userId).stream().map(OrderResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse myOrder(Long userId, Long orderId) {
        return orders.findByIdAndUserId(orderId, userId).map(OrderResponse::from)
                .orElseThrow(() -> new NotFoundException("Order not found: " + orderId));
    }

    private StockReservation reserve(Long productId, int quantity) {
        try {
            return products.reserve(productId, new StockRequest(quantity));
        } catch (FeignException.Conflict e) {
            throw new ConflictException(detailOf(e, "Not enough stock for product " + productId));
        } catch (FeignException.NotFound e) {
            throw new NotFoundException("Product not found: " + productId);
        } catch (FeignException e) {
            log.warn("product-service call failed: {}", e.getMessage());
            throw new ServiceUnavailableException("Product service is unavailable. Please try again shortly.");
        }
    }

    private void releaseAll(List<StockReservation> reserved) {
        for (StockReservation r : reserved) {
            try {
                products.release(r.productId(), new StockRequest(r.quantity()));
                log.info("Released {} x product {} after a failed order", r.quantity(), r.productId());
            } catch (RuntimeException ex) {
                // In production this would go to a retry queue; Step 4's Kafka events make it reliable.
                log.error("Could not release {} x product {}: {}", r.quantity(), r.productId(), ex.getMessage());
            }
        }
    }

    private static String detailOf(FeignException e, String fallback) {
        Matcher m = DETAIL.matcher(e.contentUTF8());
        return m.find() ? m.group(1) : fallback;
    }
}
