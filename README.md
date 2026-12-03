
# UniRegister — University Course Registration System

## Group 8 — Homework II

UniRegister is a university course registration system
designed to manage students, courses, enrollments and
registration requests.

The project uses a layered software architecture with
SOAP web services, asynchronous messaging and database
access through an ORM framework.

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

## Planned System Architecture

User Interface
    |
SOAP Web Services
    |
    +-- RabbitMQ (registration and drop requests)
    |       |
    |    Consumer
    |       |
    +-- Hibernate ORM
            |
        PostgreSQL

Read operations can access the data layer directly
through the SOAP API.

Registration and drop requests are designed to be
processed asynchronously using RabbitMQ.

## Messaging Layer

The messaging layer includes:

- Registration Producer
- Registration Consumer
- Registration Workflow Interface
- Durable Queue
- Direct Exchange
- Routing Key
- JSON Message Converter
- Automatic Acknowledgement
- Publisher Confirms
- Message Returns
- Retry Mechanism
- Dead Letter Queue
- Message Validation and Error Handling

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

## User Interface

The application includes six screens:

1. Dashboard
2. Students
3. Courses
4. Course Registration
5. My Courses
6. Registration Status

The current frontend is a responsive local prototype.
It supports simulated registration and drop operations,
student and course management, capacity validation,
duplicate enrollment checks and request tracking.

The frontend currently uses browser local storage.
Real SOAP API integration is under development.

## Prerequisites

- Java 21
- Maven
- Docker with Docker Compose
- Git
- Python 3 (optional frontend preview)

## Installation

Clone the repository:

    git clone https://github.com/gamzeectl/university-course-registration.git

    cd university-course-registration

For the messaging development branch:

    git switch feature/messaging-ui

## RabbitMQ Setup

Set a local RabbitMQ password:

    export RABBITMQ_PASSWORD=your_local_password

Start and configure RabbitMQ:

    sh setup-rabbitmq.sh

Check the container status:

    docker compose ps

RabbitMQ Management Panel:

    http://localhost:15672

Username: group8

Use the password defined in your environment variable.

## Frontend Preview

Run the local frontend preview:

    python3 -m http.server 5500 --bind 127.0.0.1 --directory src/main/resources/static

Open:

    http://localhost:5500

This preview does not connect to the real backend.

## Testing

### Messaging Unit Tests

    mvn clean "-Dtest=RegistrationProducerTest,RegistrationWorkflowConsumerTest" test

### Messaging Integration Tests

Start RabbitMQ before running these tests.

    export RUN_RABBITMQ_IT=true

    mvn clean "-Dtest=RegistrationRabbitMQIntegrationTest" test

### All Messaging Tests

    mvn clean "-Dtest=RegistrationProducerTest,RegistrationWorkflowConsumerTest,RegistrationRabbitMQIntegrationTest" test

### Messaging Test Results

| Test Class | Tests |
|---|---:|
| RegistrationProducerTest | 7 |
| RegistrationWorkflowConsumerTest | 7 |
| RegistrationRabbitMQIntegrationTest | 4 |
| Total | 18 |

The 18 messaging tests passed in the local development
environment.

## Security

- Passwords are configured through environment variables.
- Credentials must not be committed to GitHub.
- RabbitMQ ports are bound to localhost for development.
- JSON deserialization is restricted to trusted packages.
- Integration tests use a separate RabbitMQ virtual host.

## Development Status

- Messaging infrastructure: implemented and tested.
- Frontend prototype: implemented.
- Docker Compose configuration: implemented and tested.
- SOAP API: under development.
- Data Layer: under development.
- Full system integration: pending.
- Online deployment: pending.

## Branches

- main
- feature/api
- feature/messaging-ui
- feature/data-deployment

## Repository

https://github.com/gamzeectl/university-course-registration
