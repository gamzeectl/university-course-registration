package com.group8.registration.soap;
import java.util.*;
import static com.group8.registration.soap.Ports.*;
// Local demonstration only. NOT a RabbitMQ or Hibernate implementation.
public final class DemoAdapters implements Catalog, RegistrationPublisher {
    private final Map<String, Student> students = new HashMap<>();
    private final Map<String, Course> courses = new HashMap<>();
    private final Map<String, Registration> registrations = new HashMap<>();
    private final Map<List<String>, Registration> enrolled = new HashMap<>();
    private final Queue<RegistrationCommand> queue = new ArrayDeque<>();
    public synchronized boolean createStudent(Student s) { return students.putIfAbsent(s.studentId(), s) == null; }
    public synchronized boolean createCourse(Course c) { return courses.putIfAbsent(c.courseId(), c) == null; }
    public synchronized Optional<Student> student(String id) { return Optional.ofNullable(students.get(id)); }
    public synchronized Optional<Course> course(String id) { return Optional.ofNullable(courses.get(id)); }
    public synchronized List<Course> courses() { return courses.values().stream().sorted(Comparator.comparing(Course::courseId)).toList(); }
    public synchronized Optional<Registration> registration(String id) { return Optional.ofNullable(registrations.get(id)); }
    public synchronized List<Student> students() { return students.values().stream().sorted(Comparator.comparing(Student::studentId)).toList(); }
    public synchronized List<Registration> requests() { return registrations.values().stream().sorted(Comparator.comparing(Registration::requestId)).toList(); }
    public synchronized List<Registration> studentRegistrations(String id) { return enrolled.values().stream().filter(r -> r.studentId().equals(id)).sorted(Comparator.comparing(Registration::courseId)).toList(); }
    public synchronized void publish(RegistrationCommand cmd) {
        queue.add(cmd);
        registrations.put(cmd.requestId(), new Registration(cmd.requestId(), cmd.studentId(), cmd.courseId(), "QUEUED", "Waiting for processing", cmd.action()));
    }
    public synchronized void processNext() {
        RegistrationCommand cmd = queue.poll();
        if (cmd == null) return;
        Course c = courses.get(cmd.courseId());
        List<String> key = List.of(cmd.studentId(), cmd.courseId());
        String status = "REJECTED", message;
        if (cmd.action().equals("DROP")) {
            if (enrolled.remove(key) == null) message = "Student is not enrolled";
            else { courses.put(c.courseId(), new Course(c.courseId(), c.title(), c.capacity(), c.enrolled()-1)); status="DROPPED"; message="Drop completed"; }
        } else if (enrolled.containsKey(key)) message = "Student is already enrolled";
        else if (c.enrolled() >= c.capacity()) message = "Course is full";
        else {
            enrolled.put(key, new Registration(cmd.requestId(),cmd.studentId(),cmd.courseId(),"ENROLLED","Registration completed",cmd.action()));
            courses.put(c.courseId(), new Course(c.courseId(), c.title(), c.capacity(), c.enrolled() + 1));
            status = "ENROLLED"; message = "Registration completed";
        }
        registrations.put(cmd.requestId(), new Registration(cmd.requestId(), cmd.studentId(), cmd.courseId(), status, message, cmd.action()));
    }
}
