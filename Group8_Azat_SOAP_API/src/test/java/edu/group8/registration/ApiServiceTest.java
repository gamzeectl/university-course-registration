package edu.group8.registration;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class ApiServiceTest {
    private final DemoAdapters demo=new DemoAdapters();
    private final ApiService api=new ApiService(demo,demo);
    @Test void studentAndCourse() { api.createStudent("S1","Alex"); api.createCourse("C1","Software",1); assertEquals("Alex",api.getStudent("S1").name()); assertEquals(1,api.listCourses().size()); }
    @Test void duplicateStudent() { api.createStudent("S1","Alex"); assertEquals("DUPLICATE",assertThrows(ApiService.ApiException.class,()->api.createStudent("S1","Alex")).code); }
    @Test void invalidCapacity() { assertEquals("INVALID_INPUT",assertThrows(ApiService.ApiException.class,()->api.createCourse("C1","Software",0)).code); }
    @Test void unknownStudent() { assertEquals("NOT_FOUND",assertThrows(ApiService.ApiException.class,()->api.getStudent("S1")).code); }
    @Test void queuedThenEnrolled() { api.createStudent("S1","Alex"); api.createCourse("C1","Software",1); var r=api.register("S1","C1"); assertEquals("QUEUED",r.status()); demo.processNext(); assertEquals("ENROLLED",api.getRegistration(r.requestId()).status()); assertEquals(1,api.getCourse("C1").enrolled()); }
    @Test void fullCourse() { api.createStudent("S1","Alex"); api.createStudent("S2","Sam"); api.createCourse("C1","Software",1); api.register("S1","C1"); demo.processNext(); var r=api.register("S2","C1"); demo.processNext(); assertEquals("REJECTED",api.getRegistration(r.requestId()).status()); }
    @Test void publisherFailure() { api.createStudent("S1","Alex"); api.createCourse("C1","Software",1); var failing=new ApiService(demo,cmd->{throw new IllegalStateException();}); assertEquals("UNAVAILABLE",assertThrows(ApiService.ApiException.class,()->failing.register("S1","C1")).code); }
}
