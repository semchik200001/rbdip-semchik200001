package com.rbdip.bookstore.order;

import static org.assertj.core.api.Assertions.assertThat;

import com.rbdip.bookstore.order.PricingCalculator.LineItem;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PricingCalculatorTest {

    private final PricingCalculator calculator = new PricingCalculator();

    @ParameterizedTest
    @CsvSource({
        "10, 10, regular, , 100.00",
        "10, 11, regular, , 104.50",
        "100, 1, vip, , 90.00",
        "100, 1, wholesale, , 85.00",
        "100, 1, unknown, INVALID, 100.00",
        "100, 1, vip, SAVE10, 80.00",
        "100, 1, wholesale, SAVE20PERCENT, 68.00",
        "5, 1, , SAVE10, 0.00",
        "-5, 1, , , 0.00",
        "5, -1, , , 0.00",
        "5, 0, , , 0.00",
        "1000, 1, , , 1000.00",
        "1000.01, 1, , , 980.01",
        "1010, 1, , SAVE10, 1000.00",
        "1.005, 1, , , 1.01"
    })
    void preservesDiscountsAndRounding(BigDecimal price, int quantity, String type, String coupon,
                                      BigDecimal expected) {
        assertThat(calculator.calculateOrderTotal(List.of(new LineItem(price, quantity)), type, coupon))
                .isEqualTo(expected);
    }

    @Test
    void discountsOnlyBulkLinesBeforeApplyingCustomerCouponAndLargeOrderDiscounts() {
        var items = List.of(new LineItem(new BigDecimal("100"), 11), new LineItem(new BigDecimal("100"), 1));
        // (1045 + 100) * 0.90 - 10 = 1020.50, then 2% off.
        assertThat(calculator.calculateOrderTotal(items, "vip", "SAVE10")).isEqualTo(new BigDecimal("1000.09"));
    }

    @Test
    void emptyOrderCostsZero() {
        assertThat(calculator.calculateOrderTotal(List.of(), null, null)).isEqualTo(new BigDecimal("0.00"));
    }
}
