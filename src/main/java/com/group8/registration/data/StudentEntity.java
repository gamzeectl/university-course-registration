package com.group8.registration.data;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "students")
class StudentEntity {
    @Id
    Long id;

    @Column(nullable = false, length = 120)
    String name;

    @Column(nullable = false, length = 254)
    String email;

    protected StudentEntity() {}

    StudentEntity(Long id, String name, String email) {
        this.id = id;
        this.name = name;
        this.email = email;
    }
}
