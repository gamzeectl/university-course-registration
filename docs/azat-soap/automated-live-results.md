# Automated live SOAP HTTP verification

- Run: 20261206T213522Z-40bd4b
- Endpoint: http://localhost:8080/ws
- Result: **PASS**
- Passed: 38/38; failed: 0; HTTP calls: 47
- Raw evidence: `live-evidence/session-20261206T213522Z-a57dc8/20261206T213522Z-40bd4b/results.json`

These results are from the real HTTP runner, not manual SoapUI evidence. Verify that the application was using the intended PostgreSQL and RabbitMQ configuration.

| Check | Result | Notes |
|---|---|---|
| CreateStudent | PASS |  |
| CreateStudent second student | PASS |  |
| GetStudent | PASS |  |
| ListStudents | PASS |  |
| CreateCourse | PASS |  |
| GetCourse empty | PASS |  |
| ListCourses | PASS |  |
| Duplicate student | PASS |  |
| Duplicate course | PASS |  |
| Invalid email | PASS |  |
| Blank name | PASS |  |
| Missing email | PASS |  |
| Zero ID | PASS |  |
| Long overflow | PASS |  |
| Repeated ID | PASS |  |
| Capacity zero | PASS |  |
| Capacity over limit | PASS |  |
| Unknown student | PASS |  |
| Unknown course | PASS |  |
| Unknown registration | PASS |  |
| Register unknown student | PASS |  |
| RegisterCourse QUEUED | PASS |  |
| GetRegistration ENROLLED | PASS |  |
| GetCourse one seat occupied | PASS |  |
| ListStudentRegistrations active | PASS |  |
| ListRegistrationRequests history | PASS |  |
| Duplicate enrollment queued | PASS |  |
| Duplicate enrollment rejected | PASS |  |
| Capacity overflow queued | PASS |  |
| Capacity overflow rejected | PASS |  |
| Capacity unchanged after rejections | PASS |  |
| DropCourse QUEUED | PASS |  |
| GetRegistration DROPPED | PASS |  |
| GetCourse capacity restored | PASS |  |
| ListStudentRegistrations after drop | PASS |  |
| Drop absent enrollment queued | PASS |  |
| Drop absent enrollment rejected | PASS |  |
| ListRegistrationRequests drop history | PASS |  |
