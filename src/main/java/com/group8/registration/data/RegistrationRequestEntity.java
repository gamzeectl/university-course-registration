package com.group8.registration.data;

import java.time.Instant;

import jakarta.persistence.*;

@Entity
@Table(name = "registration_requests", indexes = @Index(
        name = "idx_registration_dispatch", columnList = "status,next_attempt_at,id"))
class RegistrationRequestEntity {
    enum Status { QUEUED, ENROLLED, DROPPED, REJECTED }
    enum Action { REGISTER, DROP }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    StudentEntity student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    CourseEntity course;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    Action action;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    Status status = Status.QUEUED;

    @Column(nullable = false, length = 255)
    String message = "Request accepted for processing";

    @Column(name = "next_attempt_at", nullable = false)
    Instant nextAttemptAt = Instant.now();

    protected RegistrationRequestEntity() {}

    RegistrationRequestEntity(StudentEntity student, CourseEntity course, Action action) {
        this.student = student;
        this.course = course;
        this.action = action;
    }

    void finish(Status status, String message) {
        this.status = status;
        this.message = message;
    }

}
