package edu.group8.registration;
import java.util.List;
import java.util.Optional;
public final class Ports {
    private Ports() {}
    public record Student(String studentId, String name) {}
    public record Course(String courseId, String title, int capacity, int enrolled) {}
    public record Registration(String requestId, String studentId, String courseId, String status, String message) {}
    public record RegistrationCommand(String requestId, String studentId, String courseId) {}
    // Mehmet Ege: implement using Hibernate and a relational database.
    public interface Catalog {
        boolean createStudent(Student student);
        boolean createCourse(Course course);
        Optional<Student> student(String id);
        Optional<Course> course(String id);
        List<Course> courses();
        Optional<Registration> registration(String requestId);
    }
    // Gamze: publish a command to RabbitMQ; return only after broker acceptance.
    public interface RegistrationPublisher {
        void publish(RegistrationCommand command);
    }
}
