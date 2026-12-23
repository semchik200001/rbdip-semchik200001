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
        String[] parts = request.customerFullName().split(" ", 2);
        String surname = parts.length == 1 ? "" : parts[1];
        String firstName = surname.isEmpty() ? request.customerFullName() : parts[0];
        Long id = jdbc.queryForObject("""
                INSERT INTO customers (first_name, last_name, address, phone) VALUES (?, ?, ?, ?)
                ON CONFLICT (first_name, last_name, address, phone) DO UPDATE SET phone = excluded.phone
                RETURNING id
                """, Long.class, firstName, surname, request.customerAddress(), request.customerPhone());
        return entities.getReference(Customer.class, id);
    }
}
