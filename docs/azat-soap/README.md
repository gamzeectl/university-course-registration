# SOAP API Tests

## Setup

Run the application using Java 21 and the PostgreSQL and RabbitMQ services described in the main README. Use a local test database.

- Endpoint: `http://localhost:8080/ws`
- WSDL: `http://localhost:8080/ws/registration.wsdl`
- SOAP version: 1.1

## Maven tests

After setting the local database and RabbitMQ passwords and running `setup-rabbitmq.sh`:

```bash
RUN_RABBITMQ_IT=true ./mvnw clean verify
```

## SoapUI

Import `Group8-Integrated-soapui-project.xml` through File > Import Project.

Create a student and a course, then send the registration request. Use the `requestId` from the response in GetRegistration until the status is ENROLLED. Check the active courses and request history. Send DropCourse and check its new request ID until the status is DROPPED.

The default student IDs are 910001 and 910002, and the course ID is 920001. Use new IDs consistently when repeating tests. For the capacity test, create both students and use a course with one seat before submitting the second student's registration. The FAULT requests check invalid input, duplicate records and missing records.

## Automated SOAP tests

With the application running locally:

```bash
python3 docs/azat-soap/complete_live_checks.py --confirm-test-environment
```

The script creates test data and saves the requests and responses under `live-evidence/`. Review the files before sharing them.

Results from December 7 are in [live-test-results.md](live-test-results.md). The SoapUI screenshots are in `screenshots/`.
