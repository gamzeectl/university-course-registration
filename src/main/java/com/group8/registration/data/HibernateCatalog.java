package com.group8.registration.data;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Tuple;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.group8.registration.soap.Ports;
import com.group8.registration.data.RegistrationRequestEntity.Action;

@Service
@Transactional(readOnly = true)
public class HibernateCatalog implements Ports.Catalog {
    private final EntityManager database;
    private final CatalogInserts inserts;

    HibernateCatalog(EntityManager database, CatalogInserts inserts) {
        this.database = database;
        this.inserts = inserts;
    }

    @Override
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public boolean createStudent(Ports.Student student) {
        Long id = Long.valueOf(student.studentId());
        return insert(new StudentEntity(id, student.name(), student.email()), StudentEntity.class, id);
    }

    @Override
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public boolean createCourse(Ports.Course course) {
        Long id = Long.valueOf(course.courseId());
        return insert(new CourseEntity(id, course.title(), course.capacity()), CourseEntity.class, id);
    }

    private boolean insert(Object entity, Class<?> type, Long id) {
        try {
            inserts.insert(entity);
            return true;
        } catch (DataIntegrityViolationException exception) {
            if (database.find(type, id) != null) {
                return false;
            }
            throw exception;
        }
    }

    @Override
    public Optional<Ports.Student> student(String id) {
        return Optional.ofNullable(database.find(StudentEntity.class, Long.valueOf(id)))
                .map(this::studentView);
    }

    @Override
    public Optional<Ports.Course> course(String id) {
        return database.createQuery("""
                select c.id, c.title, c.capacity, count(e.id)
                from CourseEntity c left join EnrollmentEntity e on e.course = c
                where c.id = :id
                group by c.id, c.title, c.capacity
                """, Tuple.class)
                .setParameter("id", Long.valueOf(id)).getResultList().stream().map(this::courseView).findFirst();
    }

    @Override
    public List<Ports.Student> students() {
        return database.createQuery("from StudentEntity order by id", StudentEntity.class)
                .getResultList().stream().map(this::studentView).toList();
    }

    @Override
    public List<Ports.Course> courses() {
        return database.createQuery("""
                select c.id, c.title, c.capacity, count(e.id)
                from CourseEntity c left join EnrollmentEntity e on e.course = c
                group by c.id, c.title, c.capacity order by c.id
                """, Tuple.class).getResultList().stream().map(this::courseView).toList();
    }

    @Override
    @Transactional
    public Ports.Registration queueRegistration(String studentId, String courseId, String action) {
        var request = new RegistrationRequestEntity(
                database.getReference(StudentEntity.class, Long.valueOf(studentId)),
                database.getReference(CourseEntity.class, Long.valueOf(courseId)),
                Action.valueOf(action));
        database.persist(request);
        return registrationView(request);
    }

    @Override
    public List<Ports.Registration> requests() {
        return database.createQuery("from RegistrationRequestEntity order by id", RegistrationRequestEntity.class)
                .getResultList().stream().map(this::registrationView).toList();
    }

    @Override
    public List<Ports.Registration> studentRegistrations(String studentId) {
        return database.createQuery("""
                select e.request from EnrollmentEntity e
                where e.student.id = :studentId order by e.course.id
                """, RegistrationRequestEntity.class)
                .setParameter("studentId", Long.valueOf(studentId))
                .getResultList().stream().map(this::registrationView).toList();
    }

    @Override
    public Optional<Ports.Registration> registration(String requestId) {
        return Optional.ofNullable(database.find(RegistrationRequestEntity.class, Long.valueOf(requestId)))
                .map(this::registrationView);
    }

    private Ports.Course courseView(Tuple row) {
        return new Ports.Course(row.get(0, Long.class).toString(), row.get(1, String.class),
                row.get(2, Integer.class), Math.toIntExact(row.get(3, Long.class)));
    }

    private Ports.Student studentView(StudentEntity student) {
        return new Ports.Student(student.id.toString(), student.name, student.email);
    }

    private Ports.Registration registrationView(RegistrationRequestEntity request) {
        var identifiers = database.getEntityManagerFactory().getPersistenceUnitUtil();
        return new Ports.Registration(request.id.toString(),
                identifiers.getIdentifier(request.student).toString(),
                identifiers.getIdentifier(request.course).toString(),
                request.status.name(), request.message, request.action.name());
    }
}
