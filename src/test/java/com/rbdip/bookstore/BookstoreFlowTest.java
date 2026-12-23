package com.rbdip.bookstore;

import static org.assertj.core.api.Assertions.assertThat;

import com.rbdip.bookstore.purchase.PurchaseHistory;
import com.rbdip.bookstore.reference.AbstractIntegrationTest;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;

class BookstoreFlowTest extends AbstractIntegrationTest {

    @Autowired
    private PurchaseHistory purchases;

    @Test
    void linksMultipleItemsToTheRightCustomerAndAcceptsAnonymousReviews() {
        long first = product("First");
        long second = product("Second");
        long other = product("Third");
        var order = Map.of("customerFullName", "Ada", "customerAddress", "London",
                "items", List.of(Map.of("productId", first), Map.of("productId", second, "quantity", 3)));
        assertThat(restTemplate.postForEntity("/orders", order, String.class).getStatusCode())
                .isEqualTo(HttpStatus.CREATED);
        var orders = restTemplate.getForObject("/orders", com.fasterxml.jackson.databind.JsonNode.class);
        assertThat(orders.size()).isOne();
        assertThat(orders.get(0).get("items").size()).isEqualTo(2);
        assertThat(purchases.hasPurchased(first, "Ada")).isTrue();
        assertThat(purchases.hasPurchased(second, "Ada")).isTrue();
        assertThat(purchases.hasPurchased(other, "Ada")).isFalse();
        assertThat(purchases.hasPurchased(first, "Grace")).isFalse();

        String url = "/products/" + first + "/reviews";
        assertThat(restTemplate.postForEntity(url, Map.of("rating", 5, "authorName", "Ada"), String.class)
                .getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(restTemplate.postForEntity(url, Map.of("rating", 4), String.class).getStatusCode())
                .isEqualTo(HttpStatus.CREATED);
        assertThat(restTemplate.getForObject(url, String.class)).contains("Ada", "anonymous");
    }

    @Test
    void rejectsInvalidLinesWithoutSavingPartialOrders() {
        long id = product("Book");
        for (var invalid : List.of(Map.of("productId", id, "quantity", 0), Map.of("productId", -1))) {
            var order = Map.of("customerFullName", "Ada", "customerAddress", "London",
                    "items", List.of(Map.of("productId", id), invalid));
            assertThat(restTemplate.postForEntity("/orders", order, String.class).getStatusCode())
                    .isEqualTo(HttpStatus.BAD_REQUEST);
        }
        assertThat(restTemplate.getForObject("/orders", String.class)).isEqualTo("[]");
    }

    private long product(String name) {
        var response = restTemplate.postForEntity("/products", Map.of("name", name, "price", 20), Map.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return Long.parseLong(response.getBody().get("id").toString());
    }
}
