package com.group8.registration.soap;
import java.util.UUID;
import java.util.List;
import static com.group8.registration.soap.Ports.*;
public final class ApiService {
    private final Catalog catalog;
    private final RegistrationPublisher publisher;
    public ApiService(Catalog catalog, RegistrationPublisher publisher) {
        this.catalog = catalog; this.publisher = publisher;
    }
    public static class ApiException extends RuntimeException {
        public final String code;
        public ApiException(String code, String message) { super(message); this.code = code; }
    }
    private static String id(String value) {
        if (value == null || !value.matches("[1-9][0-9]{0,18}"))
            throw new ApiException("INVALID_INPUT", "ID must be a positive Long");
        try { Long.parseLong(value); } catch (NumberFormatException e) { throw new ApiException("INVALID_INPUT", "ID exceeds Long range"); }
        return value;
    }
    private static String text(String value) {
        if (value == null || value.isBlank() || value.length() > 120)
            throw new ApiException("INVALID_INPUT", "Name or title must contain 1-120 characters");
        return value.strip();
    }
    public Student createStudent(String studentId, String name, String email) {
        if (email == null || email.length() > 254 || !email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) throw new ApiException("INVALID_INPUT", "Invalid email");
        Student s = new Student(id(studentId), text(name), email);
        if (!catalog.createStudent(s)) throw new ApiException("DUPLICATE", "Student already exists");
        return s;
    }
    public Course createCourse(String courseId, String title, int capacity) {
        if (capacity < 1 || capacity > 10000) throw new ApiException("INVALID_INPUT", "Capacity must be between 1 and 10000");
        Course c = new Course(id(courseId), text(title), capacity, 0);
        if (!catalog.createCourse(c)) throw new ApiException("DUPLICATE", "Course already exists");
        return c;
    }
    public Student getStudent(String studentId) {
        return catalog.student(id(studentId)).orElseThrow(() -> new ApiException("NOT_FOUND", "Student not found"));
    }
    public Course getCourse(String courseId) {
        return catalog.course(id(courseId)).orElseThrow(() -> new ApiException("NOT_FOUND", "Course not found"));
    }
    public List<Course> listCourses() { return catalog.courses(); }
    public List<Student> listStudents() { return catalog.students(); }
    public List<Registration> listRegistrationRequests() { return catalog.requests(); }
    public List<Registration> listStudentRegistrations(String studentId) { getStudent(studentId); return catalog.studentRegistrations(studentId); }
    public Registration register(String studentId, String courseId) { return submit(studentId, courseId, "REGISTER"); }
    public Registration drop(String studentId, String courseId) { return submit(studentId, courseId, "DROP"); }
    private Registration submit(String studentId, String courseId, String action) {
        getStudent(studentId); getCourse(courseId);
        String requestId = Long.toString(java.util.concurrent.ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE));
        try { publisher.publish(new RegistrationCommand(requestId, studentId, courseId, action)); }
        catch (RuntimeException e) { throw new ApiException("UNAVAILABLE", "Registration could not be confirmed by the messaging service"); }
        return new Registration(requestId, studentId, courseId, "QUEUED", "Request accepted for processing", action);
    }
    public Registration getRegistration(String requestId) {
        return catalog.registration(id(requestId)).orElseThrow(() -> new ApiException("NOT_FOUND", "Registration status not available; retry with the same request ID"));
    }
}
