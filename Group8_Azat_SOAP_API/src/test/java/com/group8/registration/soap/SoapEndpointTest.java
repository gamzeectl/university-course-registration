package com.group8.registration.soap;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.ws.test.server.MockWebServiceClient;
import org.springframework.xml.transform.StringSource;
import static org.springframework.ws.test.server.RequestCreators.withPayload;
import static org.springframework.ws.test.server.ResponseMatchers.*;
@SpringBootTest @ActiveProfiles("demo")
class SoapEndpointTest {
    @Autowired ApplicationContext context;
    @Test void createStudentSoap() {
        var client=MockWebServiceClient.createClient(context);
        client.sendRequest(withPayload(new StringSource("<r:CreateStudentRequest xmlns:r='https://group8.edu/course-registration'><r:studentId>1</r:studentId><r:name>Alex</r:name><r:email>student@example.edu</r:email></r:CreateStudentRequest>")))
            .andExpect(noFault()).andExpect(payload(new StringSource("<r:CreateStudentResponse xmlns:r='https://group8.edu/course-registration'><r:student><r:studentId>1</r:studentId><r:name>Alex</r:name><r:email>student@example.edu</r:email></r:student></r:CreateStudentResponse>")));
    }
    @Test void invalidCapacitySoap() {
        var client=MockWebServiceClient.createClient(context);
        client.sendRequest(withPayload(new StringSource("<r:CreateCourseRequest xmlns:r='https://group8.edu/course-registration'><r:courseId>101</r:courseId><r:title>Software</r:title><r:capacity>0</r:capacity></r:CreateCourseRequest>"))).andExpect(clientOrSenderFault());
    }
}
