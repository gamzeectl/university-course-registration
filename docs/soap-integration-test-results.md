# SOAP Frontend Integration Test Results

**Project:** University Course Registration System  
**Group:** 8  
**Test Date:** December 5, 2026  
**Test Type:** Manual Integration Testing

## Test Environment

- Java 21
- Spring Boot 3.5.7 (SOAP API)
- Spring Web Services
- Google Chrome
- HTML, CSS and JavaScript
- SOAP endpoint: http://localhost:8081/ws

## Test Results

| Test ID | Test Scenario | Result |
|---|---|---|
| UI-SOAP-01 | Create student | PASS |
| UI-SOAP-02 | Find student by ID | PASS |
| UI-SOAP-03 | Prevent duplicate student | PASS |
| UI-SOAP-04 | Create course | PASS |
| UI-SOAP-05 | Search courses | PASS |
| UI-SOAP-06 | Prevent duplicate course | PASS |
| UI-SOAP-07 | Submit registration request | PASS |
| UI-SOAP-08 | Check registration status | PASS |
| UI-SOAP-09 | Update remaining course capacity | PASS |
| UI-SOAP-10 | Display enrollment in My Courses | PASS |
| UI-SOAP-11 | Update dashboard statistics | PASS |
| UI-SOAP-12 | Reload data after page refresh | PASS |

## Test Summary

- Total tests: 12
- Passed: 12
- Failed: 0
- Success rate: 100%

## Screenshot Evidence

Test screenshots are stored in `docs/screenshots/soap-integration/`.

## Conclusion

The frontend successfully communicates with the SOAP API. Student creation, course management, registration requests and status tracking work as expected in the current demo environment.

## Current Limitations

The SOAP API currently uses an in-memory demo backend. RabbitMQ and PostgreSQL integration still need to be completed. Full student listing, email support, course dropping and complete registration history require additional API operations.

Final end-to-end testing will be performed after all system layers are integrated.