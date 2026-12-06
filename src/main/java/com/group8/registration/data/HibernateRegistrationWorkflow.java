package com.group8.registration.data;

import java.util.Objects;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.group8.registration.service.RegistrationWorkflow;
import static com.group8.registration.data.RegistrationRequestEntity.Action.*;
import static com.group8.registration.data.RegistrationRequestEntity.Status.*;

@Service
@Transactional
public class HibernateRegistrationWorkflow implements RegistrationWorkflow {
    private final EntityManager database;

    HibernateRegistrationWorkflow(EntityManager database) {
        this.database = database;
    }

    @Override
    public void registerCourse(Long requestId, Long studentId, Long courseId) {
        process(requestId, studentId, courseId, REGISTER);
    }

    @Override
    public void dropCourse(Long requestId, Long studentId, Long courseId) {
        process(requestId, studentId, courseId, DROP);
    }

    private void process(Long requestId, Long studentId, Long courseId,
            RegistrationRequestEntity.Action action) {
        var request = database.find(RegistrationRequestEntity.class, requestId, LockModeType.PESSIMISTIC_WRITE);
        var identifiers = database.getEntityManagerFactory().getPersistenceUnitUtil();
        if (request == null || request.action != action
                || !Objects.equals(identifiers.getIdentifier(request.student), studentId)
                || !Objects.equals(identifiers.getIdentifier(request.course), courseId)) {
            throw new IllegalArgumentException("Message does not match a stored registration request");
        }
        if (request.status != QUEUED) {
            return;
        }

        // Serialize changes for a course so simultaneous requests cannot take the same seat.
        var course = database.find(CourseEntity.class, courseId, LockModeType.PESSIMISTIC_WRITE);
        var existing = database.createQuery("""
                from EnrollmentEntity where student.id = :studentId and course.id = :courseId
                """, EnrollmentEntity.class)
                .setParameter("studentId", studentId)
                .setParameter("courseId", courseId)
                .getResultList();

        if (action == DROP) {
            if (existing.isEmpty()) {
                request.finish(REJECTED, "Student is not enrolled");
            } else {
                database.remove(existing.getFirst());
                request.finish(DROPPED, "Drop completed");
            }
            return;
        }

        if (!existing.isEmpty()) {
            request.finish(REJECTED, "Student is already enrolled");
            return;
        }

        long enrolled = database.createQuery("""
                select count(e) from EnrollmentEntity e where e.course.id = :courseId
                """, Long.class).setParameter("courseId", courseId).getSingleResult();
        if (enrolled >= course.capacity()) {
            request.finish(REJECTED, "Course is full");
        } else {
            database.persist(new EnrollmentEntity(request));
            request.finish(ENROLLED, "Registration completed");
        }
    }
}
