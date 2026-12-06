package com.group8.registration.data;

import jakarta.persistence.*;

@Entity
@Table(name = "enrollments", uniqueConstraints = @UniqueConstraint(
        name = "uk_enrollment_student_course", columnNames = {"student_id", "course_id"}),
        indexes = @Index(name = "idx_enrollment_course", columnList = "course_id"))
class EnrollmentEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    StudentEntity student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    CourseEntity course;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "request_id", nullable = false, unique = true)
    RegistrationRequestEntity request;

    protected EnrollmentEntity() {}

    EnrollmentEntity(RegistrationRequestEntity request) {
        student = request.student;
        course = request.course;
        this.request = request;
    }
}
