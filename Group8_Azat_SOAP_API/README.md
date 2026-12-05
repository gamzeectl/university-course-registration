# Group 8 — SOAP API
Java 21, Spring Boot 4.2.0, Spring WS. Standalone demo only until connected to the shared project.

## Run
`mvn clean test` then `mvn spring-boot:run` (default demo profile). WSDL: http://localhost:8080/ws/registration.wsdl.
In SoapUI choose New SOAP Project and import that WSDL. All 11 operations are generated from the updated XSD. The old SoapUI project is incompatible with the changed contract; do not reuse it. XML samples are in examples/. Create student 1 and course 101 first; use returned request ID for GetRegistration. Run `python3 checks/http_smoke.py` in a second terminal for automatic live regression (demo only; creates test data). No fixed waiting time in that test.

## Scope
CreateStudent, GetStudent, ListStudents, CreateCourse, GetCourse, ListCourses, RegisterCourse, DropCourse, GetRegistration, ListStudentRegistrations, ListRegistrationRequests. Student email required. Positive 64-bit numeric IDs in XML; internal API records currently hold their decimal string representation. REGISTER and DROP share asynchronous processing. ListStudentRegistrations returns current active enrollments; ListRegistrationRequests returns request history. Demo data is not persistent.

## Verification
CoreSmoke passed 25 checks with Java 21; XML examples validated against XSD, including intentional invalid capacity. Maven and live SOAP have not been run for this revision in the preparation environment. See checks/results.txt. Integration instructions in INTEGRATION.md.
