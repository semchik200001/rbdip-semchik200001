package com.rbdip.bookstore;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.flyway.target=4")
class MigrationApiTest {

    @Container
    static final PostgreSQLContainer<?> DB = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", DB::getJdbcUrl);
        registry.add("spring.datasource.username", DB::getUsername);
        registry.add("spring.datasource.password", DB::getPassword);
    }

    @Autowired
    private TestRestTemplate api;

    @Autowired
    private DataSource dataSource;

    @Test
    void servesOrdersThroughoutContract() throws Exception {
        JdbcTemplate jdbc = new JdbcTemplate(dataSource);
        jdbc.update("INSERT INTO customers(full_name) VALUES ('Old Client')");
        assertThat(jdbc.queryForObject("SELECT last_name FROM customers", String.class)).isEqualTo("Client");
        Long product = jdbc.queryForObject("INSERT INTO products(name,price) VALUES ('Book',10) RETURNING id",
                Long.class);
        placeOrder(product);
        assertThat(jdbc.queryForObject("SELECT full_name FROM customers WHERE address = 'SPb'", String.class))
                .isEqualTo("Anna De Silva");

        var running = new AtomicBoolean(true);
        var started = new CountDownLatch(1);
        try (var pool = Executors.newSingleThreadExecutor()) {
            var load = pool.submit(() -> {
                do {
                    placeOrder(product);
                    checkOrders();
                    started.countDown();
                } while (running.get());
            });
            try {
                assertThat(started.await(15, TimeUnit.SECONDS)).isTrue();
                assertThat(Flyway.configure().dataSource(dataSource).load().migrate().migrationsExecuted)
                        .isEqualTo(1);
            } finally {
                running.set(false);
            }
            load.get(15, TimeUnit.SECONDS);
        }
        placeOrder(product);
        checkOrders();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM customers", Integer.class)).isEqualTo(2);
    }

    private void placeOrder(Long product) {
        var request = Map.of("customerFullName", "Anna De Silva", "customerAddress", "SPb",
                "items", List.of(Map.of("productId", product)));
        assertThat(api.postForEntity("/orders", request, String.class).getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    private void checkOrders() {
        var response = api.getForEntity("/orders", String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("Anna De Silva", "Book");
    }
}
