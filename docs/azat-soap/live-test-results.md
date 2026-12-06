# SOAP API Integration Test Results

**Project:** University Course Registration System
**Group:** 8
**Test Date:** December 7, 2026

## Test Environment

- macOS, Java 21.0.13.1, Spring Boot 4.2.0
- SoapUI 5.10.1
- PostgreSQL 17.12 and RabbitMQ 4.2 (Docker)
- SOAP endpoint: `http://localhost:8080/ws`
- Base commit: `07a73a5`

## Maven Test Results

| Test | Passed |
|---|---:|
| ApiServiceContractTest | 4/4 |
| IntegratedSoapHttpTest | 2/2 |
| HibernateRegistrationTest | 3/3 |
| RegistrationWorkflowConsumerTest | 7/7 |
| RegistrationProducerTest | 7/7 |
| RegistrationRabbitMQIntegrationTest | 4/4 |
| UniversityCourseRegistrationApplicationTests | 1/1 |
| Total | 28/28 |

Build successful. No failures, errors or skipped tests. The SOAP HTTP JUnit tests use H2; the live HTTP and SoapUI tests use the running application with PostgreSQL and RabbitMQ.

## Automated SOAP Tests

The live test run printed 38 PASS results. It covered all 11 operations, validation, SOAP faults, duplicate enrollment, course capacity and dropping a course. The saved JSON and XML responses are under `live-evidence/`. See `automated-live-results.md` for the generated report.

## Manual SoapUI Tests

Student ID: 910001; course ID: 920001. Registration request: 6; drop request: 7.

| Check | Actual Result | Time (ms) | Result | Screenshot |
|---|---|---:|---|---|
| 01 CreateStudent | 910001; SOAP Student A; matching email | 38 | PASS | [Screenshot](screenshots/SOAP-01-CreateStudent.png) |
| 02 GetStudent | 910001; matching student data | 35 | PASS | [Screenshot](screenshots/SOAP-02-GetStudent.png) |
| 03 ListStudents | Contains student 910001 | 32 | PASS | [Screenshot](screenshots/SOAP-03-ListStudents.png) |
| 04 CreateCourse | 920001; capacity 1; enrolled 0 | 35 | PASS | [Screenshot](screenshots/SOAP-04-CreateCourse.png) |
| 05 GetCourse | 920001; capacity 1; enrolled 0 | 27 | PASS | [Screenshot](screenshots/SOAP-05-GetCourse.png) |
| 06 ListCourses | Contains course 920001 | 48 | PASS | [Screenshot](screenshots/SOAP-06-ListCourses.png) |
| 07 RegisterCourse | Request 6; QUEUED; REGISTER | 53 | PASS | [Screenshot](screenshots/SOAP-07-RegisterCourse.png) |
| 08 GetRegistration | Request 6; ENROLLED; REGISTER | 41 | PASS | [Screenshot](screenshots/SOAP-08-GetRegistration.png) |
| 09 ListStudentRegistrations | Request 6; course 920001; ENROLLED | 25 | PASS | [Screenshot](screenshots/SOAP-09-ListStudentRegistrations.png) |
| 10 ListRegistrationRequests | History includes ENROLLED, REJECTED and DROPPED | 24 | PASS | [Screenshot](screenshots/SOAP-10-ListRegistrationRequests.png) |
| 11 DropCourse | Request 7; QUEUED; DROP | 40 | PASS | [Screenshot](screenshots/SOAP-11-DropCourse.png) |
| 12 DropConfirmation | Request 7; DROPPED; Drop completed | 17 | PASS | [Screenshot](screenshots/SOAP-12-DropConfirmation.png) |
| 13 DuplicateStudent | Client Fault; DUPLICATE: Student already exists | 51 | PASS | [Screenshot](screenshots/SOAP-13-DuplicateStudent.png) |
| 14 InvalidEmail | Client Fault; INVALID_INPUT: Invalid email | 24 | PASS | [Screenshot](screenshots/SOAP-14-InvalidEmail.png) |
| 15 MissingEmail | Client Fault; Validation error | 22 | PASS | [Screenshot](screenshots/SOAP-15-MissingEmail.png) |
| 16 UnknownStudent | Client Fault; NOT_FOUND: Student not found | 29 | PASS | [Screenshot](screenshots/SOAP-16-UnknownStudent.png) |

## Summary

- All 11 SOAP operations returned the expected responses.
- The registration request changed from QUEUED to ENROLLED, and the drop request changed from QUEUED to DROPPED.
- All four selected manual fault tests returned the expected client faults.
- Total manual checks: 16 passed, 0 failed.

The other fault and capacity scenarios were covered by the automated checks. The screenshots show the selected manual checks.
