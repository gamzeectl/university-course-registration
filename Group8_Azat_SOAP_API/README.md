# Group 8 – Azat / SOAP API layer
University Course Registration System. Java 21, Spring Boot 3.5.7, Spring Web Services, SOAP 1.1, Maven. The independent demo is not the final three-layer application.

## Run in VS Code (Mac / Windows)
Open this folder (the folder containing `pom.xml`), then in terminal:
```sh
java -version
mvn -version
mvn clean test
mvn spring-boot:run
```
Open http://localhost:8080/ws/registration.wsdl in a browser or import that URL in SoapUI (File > New SOAP Project). SOAP endpoint: http://localhost:8080/ws. Default profile `demo` uses temporary in-memory adapters; restarting clears them.

## Seven SOAP operations
- CreateStudent / GetStudent: create or retrieve a student.
- CreateCourse / GetCourse / ListCourses: create or retrieve courses and see capacity/enrolled counts.
- RegisterCourse: accepts a registration command; QUEUED is not confirmation of enrollment.
- GetRegistration: poll by requestId for QUEUED / ENROLLED / REJECTED.

## Demo sequence
Use XML files in `examples` as full SOAP requests. Run CreateStudent, CreateCourse, GetStudent, GetCourse, ListCourses, RegisterCourse. Copy returned requestId into GetRegistration.xml and send. Wait for the demo consumer, then repeat GetRegistration and GetCourse. Send InvalidCapacity.xml or UnknownStudent.xml to show a SOAP fault. Repeating CreateStudent also shows a fault. On macOS:
```sh
curl -sS -H 'Content-Type: text/xml; charset=utf-8' --data-binary @examples/CreateStudent.xml http://localhost:8080/ws
```

## Integration (group members)
All members should agree on `Ports.java` before coding. See INTEGRATION.md. Real application must use `--spring.profiles.active=integration`, add both real Spring beans and their dependencies, and test RabbitMQ/Hibernate. Without the real adapters the integration profile intentionally fails to start. No fake production success. No UI, hosting, final report, or RabbitMQ/Hibernate implementation is included in Azat's part.

## Test status
The Java-only smoke test and XSD checks were run in the preparation environment. Maven and network access are unavailable there, so Spring compilation, JUnit/SOAP execution and generated WSDL must be verified on your own machine. No live results are claimed for those tests. `checks/` contains the smoke harness and actual results. Run `mvn clean test` before merging.

## For your own report and demo
Instructor allows AI during development but requires the report to be written from your own understanding. Explain `WebServiceConfig`, `SoapEndpoint`, `registration.xsd`, `ApiService`, the SOAP requests/responses and actual results from your local run. Capture screenshots of SoapUI and record your own one-minute workflow; do not fabricate results. Commit your own reviewed changes to the group repository. No final report text is supplied.

Official documentation: https://spring.io/guides/gs/producing-web-service and https://docs.spring.io/spring-ws/docs/current/reference/html/.
