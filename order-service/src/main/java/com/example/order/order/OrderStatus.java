package com.example.order.order;

/**
 * Step 3: orders are PLACED once stock is reserved.
 * Step 4 adds payment: PLACED -> PAID, or PLACED -> CANCELLED (stock released).
 */
public enum OrderStatus {
    PLACED,
    PAID,
    CANCELLED
}
