package com.rbdip.bookstore.order;

final class OrderValidator {

    private OrderValidator() {
        // Static validation only.
    }

    static void validate(CreateOrderRequest request) {
        if (request.customerFullName() == null || request.customerFullName().isBlank()) {
            throw new IllegalArgumentException("customerFullName is required");
        }
        if (request.customerAddress() == null || request.customerAddress().isBlank()) {
            throw new IllegalArgumentException("customerAddress is required");
        }
        if (request.items() == null || request.items().isEmpty()) {
            throw new IllegalArgumentException("order must contain at least one item");
        }

        request.items().forEach(OrderValidator::validateItem);
    }

    private static void validateItem(CreateOrderRequest.Item item) {
        if (item == null || item.productId() == null) {
            throw new IllegalArgumentException("productId is required");
        }
        if (item.quantity() != null && item.quantity() <= 0) {
            throw new IllegalArgumentException("quantity must be positive");
        }
    }
}
