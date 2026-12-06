package com.group8.registration.data;

import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "courses", check = @CheckConstraint(
        name = "ck_course_capacity", constraint = "capacity between 1 and 10000"))
class CourseEntity {
    @Id
    Long id;

    @Column(nullable = false, length = 120)
    String title;

    @Column(nullable = false)
    int capacity;

    protected CourseEntity() {}

    int capacity() {
        return capacity;
    }

    CourseEntity(Long id, String title, int capacity) {
        this.id = id;
        this.title = title;
        this.capacity = capacity;
    }
}
