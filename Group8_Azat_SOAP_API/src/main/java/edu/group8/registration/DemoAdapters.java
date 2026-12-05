package edu.group8.registration;
import java.util.*;
import static edu.group8.registration.Ports.*;
// Local demonstration only. NOT a RabbitMQ or Hibernate implementation.
public final class DemoAdapters implements Catalog, RegistrationPublisher {
    private final Map<String, Student> students = new HashMap<>();
    private final Map<String, Course> courses = new HashMap<>();
    private final Map<String, Registration> registrations = new HashMap<>();
    private final Set<List<String>> enrolled = new HashSet<>();
    private final Queue<RegistrationCommand> queue = new ArrayDeque<>();
    public synchronized boolean createStudent(Student s) { return students.putIfAbsent(s.studentId(), s) == null; }
    public synchronized boolean createCourse(Course c) { return courses.putIfAbsent(c.courseId(), c) == null; }
    public synchronized Optional<Student> student(String id) { return Optional.ofNullable(students.get(id)); }
    public synchronized Optional<Course> course(String id) { return Optional.ofNullable(courses.get(id)); }
    public synchronized List<Course> courses() { return courses.values().stream().sorted(Comparator.comparing(Course::courseId)).toList(); }
    public synchronized Optional<Registration> registration(String id) { return Optional.ofNullable(registrations.get(id)); }
    public synchronized void publish(RegistrationCommand cmd) {
        queue.add(cmd);
        registrations.put(cmd.requestId(), new Registration(cmd.requestId(), cmd.studentId(), cmd.courseId(), "QUEUED", "Waiting for processing"));
    }
    public synchronized void processNext() {
        RegistrationCommand cmd = queue.poll();
        if (cmd == null) return;
        Course c = courses.get(cmd.courseId());
        List<String> key = List.of(cmd.studentId(), cmd.courseId());
        String status = "REJECTED", message;
        if (enrolled.contains(key)) message = "Student is already enrolled";
        else if (c.enrolled() >= c.capacity()) message = "Course is full";
        else {
            enrolled.add(key);
            courses.put(c.courseId(), new Course(c.courseId(), c.title(), c.capacity(), c.enrolled() + 1));
            status = "ENROLLED"; message = "Registration completed";
        }
        registrations.put(cmd.requestId(), new Registration(cmd.requestId(), cmd.studentId(), cmd.courseId(), status, message));
    }
}
