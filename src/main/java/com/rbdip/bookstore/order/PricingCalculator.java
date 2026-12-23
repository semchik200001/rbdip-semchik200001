package com.rbdip.bookstore.order;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

public class PricingCalculator {

    private static final int BULK_THRESHOLD = 10;
    private static final BigDecimal BULK_FACTOR = new BigDecimal("0.95");
    private static final BigDecimal VIP_FACTOR = new BigDecimal("0.9");
    private static final BigDecimal WHOLESALE_FACTOR = new BigDecimal("0.85");
    private static final BigDecimal COUPON_FACTOR = new BigDecimal("0.8");
    private static final BigDecimal LARGE_THRESHOLD = new BigDecimal("1000");
    private static final BigDecimal LARGE_FACTOR = new BigDecimal("0.98");

    public record LineItem(BigDecimal price, int quantity) {
    }

    private static BigDecimal subtotal(LineItem item) {
        BigDecimal amount = item.price().multiply(BigDecimal.valueOf(item.quantity()));
        return item.quantity() > BULK_THRESHOLD ? amount.multiply(BULK_FACTOR) : amount;
    }

    public BigDecimal calculateOrderTotal(List<LineItem> items, String customerType, String couponCode) {
        BigDecimal subtotal = items.stream().map(PricingCalculator::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal discounted = switch (customerType) {
            case "vip" -> subtotal.multiply(VIP_FACTOR);
            case "wholesale" -> subtotal.multiply(WHOLESALE_FACTOR);
            case null, default -> subtotal;
        };
        BigDecimal total = switch (couponCode) {
            case "SAVE10" -> discounted.subtract(BigDecimal.TEN);
            case "SAVE20PERCENT" -> discounted.multiply(COUPON_FACTOR);
            case null, default -> discounted;
        };
        if (total.compareTo(LARGE_THRESHOLD) > 0) {
            total = total.multiply(LARGE_FACTOR);
        }
        return total.max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }
}
