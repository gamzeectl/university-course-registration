package com.group8.registration.soap;
import org.springframework.ws.server.endpoint.annotation.*;
import org.springframework.ws.soap.server.endpoint.annotation.SoapFault;
import org.springframework.ws.soap.server.endpoint.annotation.FaultCode;
import org.w3c.dom.*;
import javax.xml.parsers.DocumentBuilderFactory;
import static com.group8.registration.soap.Ports.*;
@Endpoint
public class SoapEndpoint {
    public static final String NS = "https://group8.edu/course-registration";
    private final ApiService service;
    public SoapEndpoint(ApiService service) { this.service = service; }
    @SoapFault(faultCode=FaultCode.CLIENT)
    public static class ClientFault extends RuntimeException { public ClientFault(String message) { super(message); } }
    @SoapFault(faultCode=FaultCode.SERVER)
    public static class ServerFault extends RuntimeException { public ServerFault(String message) { super(message); } }
    private static String value(Element request, String name) {
        NodeList nodes = request.getElementsByTagNameNS(NS, name);
        if (nodes.getLength() != 1) throw new ClientFault("INVALID_INPUT: Missing or repeated " + name);
        return nodes.item(0).getTextContent();
    }
    private static Element response(String name) {
        try {
            Document d = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
            Element e = d.createElementNS(NS, name); d.appendChild(e); return e;
        } catch (Exception e) { throw new ServerFault("Unable to build response"); }
    }
    private static Element child(Element parent, String name) {
        Element e = parent.getOwnerDocument().createElementNS(NS, name); parent.appendChild(e); return e;
    }
    private static void field(Element parent, String name, Object value) { child(parent,name).setTextContent(String.valueOf(value)); }
    private static void student(Element root, Student s) { Element e=child(root,"student"); field(e,"studentId",s.studentId()); field(e,"name",s.name()); field(e,"email",s.email()); }
    private static void course(Element root, Course c) { Element e=child(root,"course"); field(e,"courseId",c.courseId()); field(e,"title",c.title()); field(e,"capacity",c.capacity()); field(e,"enrolled",c.enrolled()); }
    private static void registration(Element root, Registration r) { Element e=child(root,"registration"); field(e,"requestId",r.requestId()); field(e,"studentId",r.studentId()); field(e,"courseId",r.courseId()); field(e,"status",r.status()); field(e,"message",r.message()); field(e,"action",r.action()); }
    private Element handle(String op, java.util.function.Consumer<Element> action) {
        try { Element root=response(op+"Response"); action.accept(root); return root; }
        catch (ApiService.ApiException e) {
            if (e.code.equals("UNAVAILABLE")) throw new ServerFault(e.code+": "+e.getMessage());
            throw new ClientFault(e.code+": "+e.getMessage());
        } catch (NumberFormatException e) { throw new ClientFault("INVALID_INPUT: Capacity must be an integer"); }
    }
    @PayloadRoot(namespace=NS, localPart="CreateStudentRequest")
    @ResponsePayload public Element createStudent(@RequestPayload Element request) {
        return handle("CreateStudent", out -> student(out, service.createStudent(value(request,"studentId"), value(request,"name"), value(request,"email"))));
    }
    @PayloadRoot(namespace=NS, localPart="GetStudentRequest")
    @ResponsePayload public Element getStudent(@RequestPayload Element request) {
        return handle("GetStudent", out -> student(out, service.getStudent(value(request,"studentId"))));
    }
    @PayloadRoot(namespace=NS, localPart="CreateCourseRequest")
    @ResponsePayload public Element createCourse(@RequestPayload Element request) {
        return handle("CreateCourse", out -> course(out, service.createCourse(value(request,"courseId"),value(request,"title"),Integer.parseInt(value(request,"capacity")))));
    }
    @PayloadRoot(namespace=NS, localPart="GetCourseRequest")
    @ResponsePayload public Element getCourse(@RequestPayload Element request) {
        return handle("GetCourse", out -> course(out, service.getCourse(value(request,"courseId"))));
    }
    @PayloadRoot(namespace=NS, localPart="ListCoursesRequest")
    @ResponsePayload public Element listCourses(@RequestPayload Element request) {
        return handle("ListCourses", out -> service.listCourses().forEach(c -> course(out,c)));
    }
    @PayloadRoot(namespace=NS, localPart="RegisterCourseRequest")
    @ResponsePayload public Element registerCourse(@RequestPayload Element request) {
        return handle("RegisterCourse", out -> registration(out,service.register(value(request,"studentId"),value(request,"courseId"))));
    }
    @PayloadRoot(namespace=NS, localPart="GetRegistrationRequest")
    @ResponsePayload public Element getRegistration(@RequestPayload Element request) {
        return handle("GetRegistration", out -> registration(out,service.getRegistration(value(request,"requestId"))));
    }
    @PayloadRoot(namespace=NS, localPart="ListStudentsRequest")
    @ResponsePayload public Element listStudents(@RequestPayload Element request) { return handle("ListStudents", out -> service.listStudents().forEach(s -> student(out,s))); }
    @PayloadRoot(namespace=NS, localPart="DropCourseRequest")
    @ResponsePayload public Element dropCourse(@RequestPayload Element request) { return handle("DropCourse", out -> registration(out,service.drop(value(request,"studentId"),value(request,"courseId")))); }
    @PayloadRoot(namespace=NS, localPart="ListStudentRegistrationsRequest")
    @ResponsePayload public Element listStudentRegistrations(@RequestPayload Element request) { return handle("ListStudentRegistrations", out -> service.listStudentRegistrations(value(request,"studentId")).forEach(r -> registration(out,r))); }
    @PayloadRoot(namespace=NS, localPart="ListRegistrationRequestsRequest")
    @ResponsePayload public Element listRegistrationRequests(@RequestPayload Element request) { return handle("ListRegistrationRequests", out -> service.listRegistrationRequests().forEach(r -> registration(out,r))); }
}
