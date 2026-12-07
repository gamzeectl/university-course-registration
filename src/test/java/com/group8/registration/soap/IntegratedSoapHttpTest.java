package com.group8.registration.soap;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Set;
import java.util.HashSet;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.validation.SchemaFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.w3c.dom.Element;
import com.group8.registration.messaging.RegistrationMessage;
import com.group8.registration.messaging.RegistrationWorkflowConsumer;
import static org.junit.jupiter.api.Assertions.*;

/** Actual Spring HTTP/SOAP + Hibernate test. H2 by default; consumer called directly, not via broker. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {"registration.outbox.enabled=false", "spring.rabbitmq.listener.simple.auto-startup=false",
        "spring.datasource.url=jdbc:h2:mem:azat-soap-http;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"})
class IntegratedSoapHttpTest {
    private static final String NS = "https://group8.edu/course-registration";
    private static final String SOAP = "http://schemas.xmlsoap.org/soap/envelope/";
    private static final String WSDL = "http://schemas.xmlsoap.org/wsdl/";
    @LocalServerPort int port;
    @Autowired RegistrationWorkflowConsumer consumer;

    @Test void allElevenOperationsAndEnrollmentLifecycle() throws Exception {
        try (var client = HttpClient.newHttpClient()) {
            var wsdl = client.send(HttpRequest.newBuilder(uri("/ws/registration.wsdl"))
                .timeout(Duration.ofSeconds(10)).GET().build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(200, wsdl.statusCode());
            var ops = parse(wsdl.body()).getElementsByTagNameNS(WSDL, "portType");
            assertEquals(1, ops.getLength());
            var declarations = ((Element) ops.item(0)).getElementsByTagNameNS(WSDL,"operation");
            Set<String> actual = new HashSet<>();
            for (int i=0; i<declarations.getLength(); i++) actual.add(((Element)declarations.item(i)).getAttribute("name"));
            assertEquals(Set.of("CreateStudent","GetStudent","ListStudents","CreateCourse","GetCourse","ListCourses",
                "RegisterCourse","GetRegistration","ListStudentRegistrations","ListRegistrationRequests","DropCourse"), actual);
            String sid = "810001", second = "810002", cid = "820001";
            String student = field("studentId",sid), course = field("courseId",cid), pair = student+course;
            assertEquals(sid, value(ok(client,"CreateStudent",student+field("name","SOAP &amp; Test")+field("email","first@example.test")),"studentId"));
            ok(client,"CreateStudent",field("studentId",second)+field("name","Second")+field("email","second@example.test"));
            assertEquals("SOAP & Test",value(ok(client,"GetStudent",student),"name"));
            assertContains(ok(client,"ListStudents",""),"studentId",sid);
            assertEquals("0",value(ok(client,"CreateCourse",course+field("title","Integration")+field("capacity","1")),"enrolled"));
            assertEquals("0",value(ok(client,"GetCourse",course),"enrolled"));
            assertContains(ok(client,"ListCourses",""),"courseId",cid);
            String registered = submit(client,"RegisterCourse",pair,"REGISTER");
            assertEquals("QUEUED",status(client,registered));
            process(registered,sid,cid,"REGISTER");
            assertEquals("ENROLLED",status(client,registered));
            assertEquals("1",value(ok(client,"GetCourse",course),"enrolled"));
            assertContains(ok(client,"ListStudentRegistrations",student),"requestId",registered);
            assertContains(ok(client,"ListRegistrationRequests",""),"requestId",registered);
            String duplicate = submit(client,"RegisterCourse",pair,"REGISTER");
            process(duplicate,sid,cid,"REGISTER");
            assertEquals("REJECTED",status(client,duplicate));
            String full = submit(client,"RegisterCourse",field("studentId",second)+course,"REGISTER");
            process(full,second,cid,"REGISTER");
            assertEquals("REJECTED",status(client,full));
            assertEquals("1",value(ok(client,"GetCourse",course),"enrolled"));
            String drop = submit(client,"DropCourse",pair,"DROP");
            process(drop,sid,cid,"DROP");
            assertEquals("DROPPED",status(client,drop));
            assertEquals("0",value(ok(client,"GetCourse",course),"enrolled"));
            assertEquals(0,ok(client,"ListStudentRegistrations",student).getElementsByTagNameNS(NS,"registration").getLength());
            assertContains(ok(client,"ListRegistrationRequests",""),"requestId",drop);
            assertEquals("ENROLLED",status(client,registered));
            String missing = submit(client,"DropCourse",pair,"DROP");
            process(missing,sid,cid,"DROP");
            assertEquals("REJECTED",status(client,missing));
        }
    }

    @Test void validationAndSoapClientFaults() throws Exception {
        try (var client = HttpClient.newHttpClient()) {
            String student = field("studentId","810011"), course = field("courseId","820011");
            String name = field("name","Validation"), email=field("email","validation@example.test");
            String title=field("title","Validation"), cap=field("capacity","1");
            fault(client,"CreateStudent",student+name,null); // XSD
            fault(client,"CreateStudent",student+name+field("email","bad-email"),"INVALID_INPUT");
            fault(client,"CreateStudent",student+field("name","   ")+email,"INVALID_INPUT");
            fault(client,"GetStudent",field("studentId","0"),null);
            fault(client,"GetStudent",field("studentId","9223372036854775808"),null);
            fault(client,"GetStudent",student+student,null);
            fault(client,"CreateCourse",course+title+field("capacity","0"),null);
            fault(client,"CreateCourse",course+title+field("capacity","10001"),null);
            fault(client,"GetStudent",student,"NOT_FOUND");
            fault(client,"GetCourse",course,"NOT_FOUND");
            fault(client,"GetRegistration",field("requestId","9223372036854775807"),"NOT_FOUND");
            fault(client,"RegisterCourse",student+course,"NOT_FOUND");
            ok(client,"CreateStudent",student+name+email);
            ok(client,"CreateCourse",course+title+cap);
            fault(client,"CreateStudent",student+name+email,"DUPLICATE");
            fault(client,"CreateCourse",course+title+cap,"DUPLICATE");
            assertEquals("Validation",value(ok(client,"GetStudent",student),"name"));
            assertEquals("0",value(ok(client,"GetCourse",course),"enrolled"));
        }
    }

    private URI uri(String path) { return URI.create("http://127.0.0.1:"+port+path); }
    private static String field(String name,String xml) { return "<r:"+name+">"+xml+"</r:"+name+">"; }
    private HttpResponse<String> send(HttpClient client,String op,String fields) throws Exception {
        String envelope="<soap:Envelope xmlns:soap=\""+SOAP+"\" xmlns:r=\""+NS+"\"><soap:Body><r:"+op+"Request>"+fields+"</r:"+op+"Request></soap:Body></soap:Envelope>";
        return client.send(HttpRequest.newBuilder(uri("/ws")).timeout(Duration.ofSeconds(10))
            .header("Content-Type","text/xml; charset=utf-8").header("SOAPAction","\"\"")
            .POST(HttpRequest.BodyPublishers.ofString(envelope)).build(),HttpResponse.BodyHandlers.ofString());
    }
    private static Element parse(String xml) throws Exception {
        var f=DocumentBuilderFactory.newInstance(); f.setNamespaceAware(true);
        f.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
        f.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD,""); f.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA,"");
        return f.newDocumentBuilder().parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8))).getDocumentElement();
    }
    private static Element payload(String xml) throws Exception {
        var root=parse(xml); assertEquals(SOAP,root.getNamespaceURI()); assertEquals("Envelope",root.getLocalName());
        var body=(Element)root.getElementsByTagNameNS(SOAP,"Body").item(0); assertNotNull(body);
        for(var n=body.getFirstChild(); n!=null; n=n.getNextSibling()) if(n instanceof Element e) return e;
        throw new AssertionError("Missing SOAP payload");
    }
    private Element ok(HttpClient client,String op,String fields) throws Exception {
        var resp=send(client,op,fields); assertEquals(200,resp.statusCode(),resp.body());
        var p=payload(resp.body()); assertEquals(NS,p.getNamespaceURI()); assertEquals(op+"Response",p.getLocalName());
        var f=SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
        f.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD,""); f.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA,"");
        f.newSchema(getClass().getResource("/registration.xsd")).newValidator().validate(new DOMSource(p));
        return p;
    }
    private void fault(HttpClient client,String op,String fields,String code) throws Exception {
        var resp=send(client,op,fields); assertTrue(resp.statusCode()==400||resp.statusCode()==500,resp.body());
        var p=payload(resp.body()); assertEquals(SOAP,p.getNamespaceURI()); assertEquals("Fault",p.getLocalName());
        String fault=p.getElementsByTagNameNS("*","faultcode").item(0).getTextContent();
        assertEquals("Client",fault.substring(fault.lastIndexOf(':')+1));
        if(code!=null) assertTrue(p.getElementsByTagNameNS("*","faultstring").item(0).getTextContent().contains(code),resp.body());
    }
    private static String value(Element e,String name) { var nodes=e.getElementsByTagNameNS(NS,name); assertEquals(1,nodes.getLength(),name); return nodes.item(0).getTextContent(); }
    private static void assertContains(Element e,String name,String expected) {
        var nodes=e.getElementsByTagNameNS(NS,name);
        for(int i=0;i<nodes.getLength();i++) if(expected.equals(nodes.item(i).getTextContent())) return;
        fail("Missing "+name+"="+expected);
    }
    private String submit(HttpClient client,String op,String fields,String action) throws Exception {
        var p=ok(client,op,fields); assertEquals("QUEUED",value(p,"status")); assertEquals(action,value(p,"action"));
        return value(p,"requestId");
    }
    private String status(HttpClient client,String id) throws Exception { return value(ok(client,"GetRegistration",field("requestId",id)),"status"); }
    private void process(String id,String student,String course,String action) { consumer.receiveMessage(new RegistrationMessage(Long.valueOf(id),Long.valueOf(student),Long.valueOf(course),action)); }
}
