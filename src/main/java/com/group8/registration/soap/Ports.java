package com.group8.registration.soap;
import java.util.List;
import java.util.Optional;
public final class Ports {
    private Ports() {}
    public record Student(String studentId, String name, String email) {}
    public record Course(String courseId, String title, int capacity, int enrolled) {}
    public record Registration(String requestId, String studentId, String courseId, String status, String message, String action) {}
    public record RegistrationCommand(String requestId, String studentId, String courseId, String action) {}
    public interface Catalog {
        Registration queueRegistration(String studentId, String courseId, String action);
        boolean createStudent(Student student);
        boolean createCourse(Course course);
        Optional<Student> student(String id);
        Optional<Course> course(String id);
        List<Course> courses();
        List<Student> students();
        List<Registration> requests();
        List<Registration> studentRegistrations(String studentId);
        Optional<Registration> registration(String requestId);
    }
    // Gamze: publish a command to RabbitMQ; return only after broker acceptance.
    public interface RegistrationPublisher {
        void publish(RegistrationCommand command);
    }
}
