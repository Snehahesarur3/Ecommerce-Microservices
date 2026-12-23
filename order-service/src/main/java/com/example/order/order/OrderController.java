package com.example.order.order;

import com.example.order.order.OrderDtos.OrderResponse;
import com.example.order.order.OrderDtos.PlaceOrderRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** X-User-Id / X-User-Email are set by the API Gateway after verifying the JWT. */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService service;

    public OrderController(OrderService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse place(@RequestHeader("X-User-Id") Long userId,
                               @RequestHeader("X-User-Email") String userEmail,
                               @Valid @RequestBody PlaceOrderRequest request) {
        return service.placeOrder(userId, userEmail, request);
    }

    @GetMapping
    public List<OrderResponse> mine(@RequestHeader("X-User-Id") Long userId) {
        return service.myOrders(userId);
    }

    @GetMapping("/{id}")
    public OrderResponse one(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
        return service.myOrder(userId, id);
    }
}
