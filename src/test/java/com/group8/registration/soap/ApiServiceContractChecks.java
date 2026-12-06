package com.group8.registration.soap;

import java.util.*;
import static com.group8.registration.soap.Ports.*;

/** Test-only catalog double. Does not start a demo server or replace production beans. */
public final class ApiServiceContractChecks {
    private ApiServiceContractChecks() {}
    private static void equal(Object expected, Object actual) {
        if (!Objects.equals(expected, actual)) throw new AssertionError("Expected " + expected + "; got " + actual);
    }
    private static void fault(String code, Runnable action) {
        try { action.run(); } catch (ApiService.ApiException e) { equal(code, e.code); return; }
        throw new AssertionError("Expected API fault " + code);
    }
    private static final class TestCatalog implements Catalog {
        final Map<String, Student> students = new LinkedHashMap<>();
        final Map<String, Course> courses = new LinkedHashMap<>();
        final Map<String, Registration> requests = new LinkedHashMap<>();
        @Override public boolean createStudent(Student s) { return students.putIfAbsent(s.studentId(), s) == null; }
        @Override public boolean createCourse(Course c) { return courses.putIfAbsent(c.courseId(), c) == null; }
        @Override public Optional<Student> student(String id) { return Optional.ofNullable(students.get(id)); }
        @Override public Optional<Course> course(String id) { return Optional.ofNullable(courses.get(id)); }
        @Override public List<Student> students() { return List.copyOf(students.values()); }
        @Override public List<Course> courses() { return List.copyOf(courses.values()); }
        @Override public List<Registration> requests() { return List.copyOf(requests.values()); }
        @Override public Optional<Registration> registration(String id) { return Optional.ofNullable(requests.get(id)); }
        @Override public List<Registration> studentRegistrations(String id) {
            return requests.values().stream().filter(r -> r.studentId().equals(id) && r.status().equals("ENROLLED")).toList();
        }
        @Override public Registration queueRegistration(String sid, String cid, String action) {
            String id = String.valueOf(requests.size()+1L);
            Registration r = new Registration(id,sid,cid,"QUEUED","Accepted",action);
            requests.put(id,r); return r;
        }
    }
    static void studentAndCourseOperations() {
        TestCatalog c = new TestCatalog(); ApiService api = new ApiService(c);
        Student s = api.createStudent("101"," Ada ","ada@example.test");
        equal(new Student("101","Ada","ada@example.test"),s);
        equal(s,api.getStudent("101")); equal(List.of(s),api.listStudents());
        Course course = api.createCourse("201"," Testing ",1);
        equal(new Course("201","Testing",1,0),course);
        equal(course,api.getCourse("201")); equal(List.of(course),api.listCourses());
        fault("DUPLICATE",()->api.createStudent("101","Duplicate","dup@example.test"));
        fault("DUPLICATE",()->api.createCourse("201","Duplicate",1));
        equal(s,api.getStudent("101")); equal(course,api.getCourse("201"));
    }
    static void validation() {
        TestCatalog c = new TestCatalog(); ApiService api = new ApiService(c);
        for (String id : Arrays.asList(null,"","0","-1","S101","001","+1","9223372036854775808")) {
            fault("INVALID_INPUT",()->api.getStudent(id));
            fault("INVALID_INPUT",()->api.createStudent(id,"Test","x@example.test"));
        }
        for (String email : Arrays.asList(null,"bad-email","a@b","a b@example.test","a".repeat(250)+"@b.test"))
            fault("INVALID_INPUT",()->api.createStudent("101","Test",email));
        for (String name : Arrays.asList(null,"","   ","x".repeat(121)))
            fault("INVALID_INPUT",()->api.createStudent("101",name,"x@example.test"));
        for (int capacity : new int[]{-1,0,10001})
            fault("INVALID_INPUT",()->api.createCourse("201","Test",capacity));
        equal(0,c.students.size()); equal(0,c.courses.size());
        equal("9223372036854775807",api.createStudent("9223372036854775807","Boundary","x@example.test").studentId());
        equal(10000,api.createCourse("201","Boundary",10000).capacity());
    }
    static void registrationOperations() {
        TestCatalog c = new TestCatalog(); ApiService api = new ApiService(c);
        api.createStudent("101","Ada","ada@example.test"); api.createCourse("201","Test",1);
        Registration r = api.register("101","201");
        equal("REGISTER",r.action()); equal("QUEUED",r.status()); equal("101",r.studentId()); equal("201",r.courseId());
        equal(r,api.getRegistration(r.requestId())); equal(List.of(r),api.listRegistrationRequests());
        equal(List.of(),api.listStudentRegistrations("101"));
        Registration enrolled = new Registration(r.requestId(),"101","201","ENROLLED","Complete","REGISTER");
        c.requests.put(r.requestId(),enrolled);
        equal(List.of(enrolled),api.listStudentRegistrations("101"));
        Registration drop = api.drop("101","201"); equal("DROP",drop.action()); equal("QUEUED",drop.status());
        equal(List.of(enrolled,drop),api.listRegistrationRequests());
    }
    static void unknownEntitiesCannotQueueRequests() {
        TestCatalog c = new TestCatalog(); ApiService api = new ApiService(c);
        fault("NOT_FOUND",()->api.getStudent("101")); fault("NOT_FOUND",()->api.getCourse("201"));
        fault("NOT_FOUND",()->api.getRegistration("1")); fault("NOT_FOUND",()->api.listStudentRegistrations("101"));
        fault("NOT_FOUND",()->api.register("101","201"));
        api.createStudent("101","Ada","ada@example.test");
        fault("NOT_FOUND",()->api.register("101","201")); fault("NOT_FOUND",()->api.drop("101","201"));
        equal(0,c.requests.size());
    }
    public static void main(String[] args) {
        studentAndCourseOperations(); System.out.println("PASS studentAndCourseOperations");
        validation(); System.out.println("PASS validation");
        registrationOperations(); System.out.println("PASS registrationOperations");
        unknownEntitiesCannotQueueRequests(); System.out.println("PASS unknownEntitiesCannotQueueRequests");
    }
}
