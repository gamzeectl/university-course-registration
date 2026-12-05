package com.group8.registration.soap;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class ApiServiceTest {
    private final DemoAdapters demo=new DemoAdapters();
    private final ApiService api=new ApiService(demo,demo);
    @Test void studentAndCourse() { api.createStudent("1","Alex","student@example.edu"); api.createCourse("101","Software",1); assertEquals("Alex",api.getStudent("1").name()); assertEquals(1,api.listCourses().size()); }
    @Test void duplicateStudent() { api.createStudent("1","Alex","student@example.edu"); assertEquals("DUPLICATE",assertThrows(ApiService.ApiException.class,()->api.createStudent("1","Alex","student@example.edu")).code); }
    @Test void invalidCapacity() { assertEquals("INVALID_INPUT",assertThrows(ApiService.ApiException.class,()->api.createCourse("101","Software",0)).code); }
    @Test void unknownStudent() { assertEquals("NOT_FOUND",assertThrows(ApiService.ApiException.class,()->api.getStudent("1")).code); }
    @Test void queuedThenEnrolled() { api.createStudent("1","Alex","student@example.edu"); api.createCourse("101","Software",1); var r=api.register("1","101"); assertEquals("QUEUED",r.status()); demo.processNext(); assertEquals("ENROLLED",api.getRegistration(r.requestId()).status()); assertEquals(1,api.getCourse("101").enrolled()); }
    @Test void fullCourse() { api.createStudent("1","Alex","student@example.edu"); api.createStudent("2","Sam","student@example.edu"); api.createCourse("101","Software",1); api.register("1","101"); demo.processNext(); var r=api.register("2","101"); demo.processNext(); assertEquals("REJECTED",api.getRegistration(r.requestId()).status()); }
    @Test void publisherFailure() { api.createStudent("1","Alex","student@example.edu"); api.createCourse("101","Software",1); var failing=new ApiService(demo,cmd->{throw new IllegalStateException();}); assertEquals("UNAVAILABLE",assertThrows(ApiService.ApiException.class,()->failing.register("1","101")).code); }
    @Test void listAndDrop() { api.createStudent("1","Alex","alex@example.edu"); api.createCourse("101","Software",1); assertEquals(1,api.listStudents().size()); var r=api.register("1","101"); demo.processNext(); assertEquals(1,api.listStudentRegistrations("1").size()); var drop=api.drop("1","101"); demo.processNext(); assertEquals("DROPPED",api.getRegistration(drop.requestId()).status()); assertEquals(0,api.getCourse("101").enrolled()); assertTrue(api.listStudentRegistrations("1").isEmpty()); assertEquals(2,api.listRegistrationRequests().size()); }
    @Test void invalidEmail() { assertEquals("INVALID_INPUT",assertThrows(ApiService.ApiException.class,()->api.createStudent("1","Alex","invalid")).code); }
}
