package com.rbdip.bookstore.order;

import jakarta.persistence.EntityManager;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
class CustomerDirectory {

    private final JdbcTemplate jdbc;
    private final EntityManager entities;

    CustomerDirectory(JdbcTemplate jdbc, EntityManager entities) {
        this.jdbc = jdbc;
        this.entities = entities;
    }

    Customer resolve(CreateOrderRequest request) {
        Long id = jdbc.queryForObject("""
                INSERT INTO customers (full_name, address, phone) VALUES (?, ?, ?)
                ON CONFLICT (full_name, address, phone) DO UPDATE SET phone = excluded.phone
                RETURNING id
                """, Long.class, request.customerFullName(), request.customerAddress(), request.customerPhone());
        return entities.getReference(Customer.class, id);
    }
}
