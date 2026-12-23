package com.rbdip.bookstore.order;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "customers")
class Customer {

    @Id
    private Long id;

    @Column(name = "full_name")
    private String fullName;

    String fullName() {
        return fullName;
    }
}
