package com.group8.registration.data;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import com.group8.registration.messaging.RegistrationMessage;
import com.group8.registration.messaging.RegistrationWorkflowConsumer;
import com.group8.registration.soap.ApiService;
import com.group8.registration.soap.Ports.Registration;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class HibernateRegistrationTest {
    @LocalServerPort int port;
    @Autowired ApiService api;
    @Autowired RegistrationDispatch dispatch;
    @Autowired RegistrationWorkflowConsumer consumer;

    @Test
    void queuesAndProcessesCommandsWithoutDuplicatingEnrollments() {
        api.createStudent("101", "Ada", "ada@example.com");
        api.createCourse("201", "Software Architecture", 1);
        var duplicate = assertThrows(ApiService.ApiException.class,
                () -> api.createStudent("101", "Different name", "another@example.com"));
        assertEquals("DUPLICATE", duplicate.code);
        assertEquals("Ada", api.getStudent("101").name());

        var registered = api.register("101", "201");
        long registerId = Long.parseLong(registered.requestId());
        assertEquals("QUEUED", api.getRegistration(registered.requestId()).status());
        assertTrue(dispatch.dueRequests().contains(registerId));
        var command = dispatch.claim(registerId);
        assertNotNull(command);
        assertNull(dispatch.claim(registerId));

        var message = new RegistrationMessage(registerId, Long.valueOf(command.studentId()),
                Long.valueOf(command.courseId()), command.action());
        consumer.receiveMessage(message);
        consumer.receiveMessage(message);

        assertEquals("ENROLLED", api.getRegistration(registered.requestId()).status());
        assertEquals(1, api.getCourse("201").enrolled());
        assertEquals(1, api.listStudentRegistrations("101").size());

        var secondRegister = api.register("101", "201");
        process(secondRegister);
        assertEquals("REJECTED", api.getRegistration(secondRegister.requestId()).status());

        var dropped = api.drop("101", "201");
        process(dropped);
        consumer.receiveMessage(message);
        assertEquals("DROPPED", api.getRegistration(dropped.requestId()).status());
        assertTrue(api.listStudentRegistrations("101").isEmpty());
        assertEquals(0, api.getCourse("201").enrolled());
        assertEquals("ENROLLED", api.getRegistration(registered.requestId()).status());
    }

    @Test
    void concurrentRequestsCannotOverbookTheLastSeat() throws Exception {
        api.createStudent("102", "Deniz", "deniz@example.com");
        api.createStudent("103", "Ece", "ece@example.com");
        api.createCourse("202", "Testing", 1);
        var first = api.register("102", "202");
        var second = api.register("103", "202");

        try (var executor = Executors.newFixedThreadPool(2)) {
            Callable<Void> processFirst = () -> { process(first); return null; };
            Callable<Void> processSecond = () -> { process(second); return null; };
            for (var result : executor.invokeAll(List.of(processFirst, processSecond))) {
                result.get();
            }
        }

        var statuses = List.of(api.getRegistration(first.requestId()).status(),
                api.getRegistration(second.requestId()).status());
        assertTrue(statuses.contains("ENROLLED"));
        assertTrue(statuses.contains("REJECTED"));
        assertEquals(1, api.getCourse("202").enrolled());
    }

    @Test
    void soapEndpointWritesToHibernateCatalog() throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/ws"))
                .header("Content-Type", "text/xml; charset=utf-8")
                .POST(HttpRequest.BodyPublishers.ofString("""
                        <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/"
                            xmlns:r="https://group8.edu/course-registration">
                          <soap:Body>
                            <r:CreateStudentRequest>
                              <r:studentId>104</r:studentId>
                              <r:name>SOAP Student</r:name>
                              <r:email>soap@example.com</r:email>
                            </r:CreateStudentRequest>
                          </soap:Body>
                        </soap:Envelope>
                        """)).build();
        try (var client = HttpClient.newHttpClient()) {
            var response = client.send(request, HttpResponse.BodyHandlers.ofString());
            assertEquals(200, response.statusCode(), response.body());
            assertTrue(response.body().contains("CreateStudentResponse"), response.body());
        }
        assertEquals("SOAP Student", api.getStudent("104").name());
    }

    private void process(Registration request) {
        consumer.receiveMessage(new RegistrationMessage(Long.valueOf(request.requestId()),
                Long.valueOf(request.studentId()), Long.valueOf(request.courseId()), request.action()));
    }
}
