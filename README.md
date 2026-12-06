
# UniRegister — University Course Registration System

## Group 8 — Homework II

UniRegister is a university course registration system designed to manage students, courses, enrollments and registration requests.

The application integrates SOAP web services, asynchronous RabbitMQ messaging, Hibernate ORM, PostgreSQL and a responsive web interface.

## Team Members and Responsibilities

| Member | Responsibility |
|---|---|
| Azat | SOAP API Layer |
| Gamze | RabbitMQ Messaging Layer and User Interface |
| Mehmet Ege | Hibernate Data Layer and Deployment |

## Technologies

- Java 21
- Spring Boot
- Spring Web Services (SOAP)
- RabbitMQ
- Hibernate ORM
- PostgreSQL
- HTML, CSS and JavaScript
- Docker and Docker Compose
- Maven
- JUnit and Mockito
- Git and GitHub

## System Architecture

```text
User Interface
      |
SOAP Web Services
      |
Hibernate Catalog
      |
PostgreSQL (Registration Requests)
      |
Registration Outbox
      |
RabbitMQ Producer
      |
Registration Queue
      |
RabbitMQ Consumer
      |
Hibernate Registration Workflow
      |
PostgreSQL (Updated Registration Status)
```

Read operations access the database through the SOAP API and Hibernate data layer.

Registration and drop requests are stored in the database and processed asynchronously through RabbitMQ.

The registration outbox supports retrying pending requests when message publication or processing is interrupted.

## SOAP API Operations

| Operation | Description |
|---|---|
| CreateStudent | Create a student |
| GetStudent | Retrieve a student |
| ListStudents | List all students |
| CreateCourse | Create a course |
| GetCourse | Retrieve a course |
| ListCourses | List all courses |
| RegisterCourse | Submit a registration request |
| DropCourse | Submit a drop request |
| GetRegistration | Check request status |
| ListStudentRegistrations | List active student enrollments |
| ListRegistrationRequests | List registration history |

SOAP Endpoint:

    http://localhost:8080/ws

WSDL:

    http://localhost:8080/ws/registration.wsdl

Namespace:

    https://group8.edu/course-registration

## Messaging Layer

The messaging layer includes:

- Registration Producer
- Registration Consumer
- Durable Queue
- Direct Exchange
- Routing Key
- JSON Message Converter
- Automatic Acknowledgement
- Publisher Confirms
- Message Returns
- Retry Mechanism
- Dead Letter Queue
- Message Validation
- Error Handling
- Registration Outbox

### RabbitMQ Configuration

| Component | Name |
|---|---|
| Queue | registration.queue |
| Exchange | registration.exchange |
| Routing Key | registration.request |
| Dead Letter Queue | registration.dlq |
| Dead Letter Exchange | registration.dlx |
| Dead Letter Routing Key | registration.failed |
| Integration Test VHost | registration-it |

### Registration Statuses

| Status | Description |
|---|---|
| QUEUED | Request is waiting for processing |
| ENROLLED | Registration completed successfully |
| DROPPED | Course dropped successfully |
| REJECTED | Request rejected |

## Data Layer

Hibernate ORM and PostgreSQL provide persistent storage for:

- Students
- Courses
- Enrollments
- Registration requests

The registration workflow supports:

- Duplicate enrollment prevention
- Course capacity validation
- Course registration
- Course withdrawal
- Transaction management
- Persistent registration history

## User Interface

The application includes six screens:

1. Dashboard
2. Students
3. Courses
4. Course Registration
5. My Courses
6. Registration Status

The frontend communicates with the real SOAP API.

Student information, course information, active enrollments and registration history are retrieved from the backend.

Registration requests remain available after restarting the application or opening a new browser session.

## Prerequisites

- Java 21
- Maven
- Docker with Docker Compose
- Git

## Installation

Clone the repository:

    git clone https://github.com/gamzeectl/university-course-registration.git

    cd university-course-registration

### Environment Variables

Configure local passwords before starting the services:

    export DB_PASSWORD='your_database_password'
    export RABBITMQ_PASSWORD='your_rabbitmq_password'
    export DB_URL='jdbc:postgresql://127.0.0.1:5432/registration'

For existing Docker volumes, use the previously configured passwords.

### Start PostgreSQL

    docker compose up -d postgres

### Start RabbitMQ

    sh setup-rabbitmq.sh

Check the container status:

    docker compose ps

RabbitMQ Management Panel:

    http://localhost:15672

Username: group8

Use the configured RabbitMQ password.

### Start the Application

    mvn spring-boot:run

Open the application:

    http://localhost:8080

## Testing

### Standard Tests

    mvn clean test

### All Tests Including RabbitMQ Integration Tests

Ensure PostgreSQL and RabbitMQ are running.

    export RUN_RABBITMQ_IT=true

    mvn clean test

### Automated Test Results

Latest local test execution: December 6, 2026.

| Metric | Result |
|---|---:|
| Total Tests | 22 |
| Passed | 22 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |
| Build Status | SUCCESS |

### Manual Integration Tests

| Test | Result |
|---|---|
| Dashboard data retrieval | Passed |
| Student management | Passed |
| Course management | Passed |
| Course registration | Passed |
| Duplicate enrollment prevention | Passed |
| Course capacity validation | Passed |
| Course withdrawal | Passed |
| Registration history retrieval | Passed |
| Data persistence after application restart | Passed |
| RabbitMQ message publication and acknowledgement | Passed |
| Dead Letter Queue inspection | Completed |

These results were obtained in the local development environment.

## Security

- Passwords are configured through environment variables.
- Credentials must not be committed to GitHub.
- RabbitMQ and PostgreSQL ports are bound to localhost for development.
- JSON deserialization is restricted to trusted packages.
- RabbitMQ integration tests use a separate virtual host.

## Documentation

Additional development documentation and test evidence are available in the docs directory.

- Frontend test results
- Messaging test results
- SOAP integration test results
- Data layer development documentation
- Test screenshots

## Development Status

| Component | Status |
|---|---|
| SOAP API | Integrated |
| RabbitMQ Messaging | Implemented and tested |
| Hibernate Data Layer | Integrated |
| PostgreSQL Database | Implemented and tested locally |
| User Interface | Integrated and tested |
| Docker Compose | Implemented |
| Local System Integration | Tested |
| Automated Tests | 22/22 Passed |
| Final SOAP Review | Pending |
| Online Deployment | Pending |

## Repository

https://github.com/gamzeectl/university-course-registration
