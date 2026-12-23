package com.rbdip.bookstore;

import static org.assertj.core.api.Assertions.assertThat;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.postgresql.ds.PGSimpleDataSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.containers.PostgreSQLContainer;

class LegacyDataTest {

    @Test
    void migratesLegacyOrdersWithoutMergingDistinctCustomersOrLosingItems() {
        try (var db = new PostgreSQLContainer<>("postgres:16-alpine")) {
            db.start();
            var source = new PGSimpleDataSource();
            source.setUrl(db.getJdbcUrl());
            source.setUser(db.getUsername());
            source.setPassword(db.getPassword());
            var jdbc = new JdbcTemplate(source);
            Flyway.configure().dataSource(source).target("1").load().migrate();
            jdbc.update("INSERT INTO orders(customer_full_name) VALUES ('Anna'), ('Anna '), ('Anna')");
            jdbc.update("INSERT INTO products(name,price) VALUES ('Book', 25)");
            jdbc.update("""
                    INSERT INTO order_items(order_id,product_name,product_price)
                    VALUES (1,'Book',25), (2,'Book',20), (3,'Book',25)
                    """);

            Flyway.configure().dataSource(source).load().migrate();

            assertThat(jdbc.queryForObject("SELECT count(*) FROM customers", Integer.class)).isEqualTo(2);
            assertThat(jdbc.queryForList("""
                    SELECT c.first_name FROM orders o JOIN customers c ON o.customer_id = c.id ORDER BY o.id
                    """, String.class)).containsExactly("Anna", "Anna ", "Anna");
            assertThat(jdbc.queryForList("""
                    SELECT p.price FROM order_items i JOIN products p ON i.product_id = p.id ORDER BY i.order_id
                    """, Integer.class)).containsExactly(25, 20, 25);
        }
    }
}
