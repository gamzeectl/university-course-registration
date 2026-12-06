
# Messaging Layer Test Results

## Test Environment

- Project: UniRegister
- Group: 8
- Operating System: macOS
- Java: 21
- Framework: Spring Boot
- Message Broker: RabbitMQ 4.2.9
- Container Environment: Docker Compose
- Testing Frameworks: JUnit and Mockito
- Integration Test Virtual Host: registration-it

## Unit Testing

### RegistrationProducerTest

| ID | Test Scenario | Result |
|---|---|---|
| P01 | Register message publishing | PASS |
| P02 | Drop message publishing | PASS |
| P03 | Multiple message publishing | PASS |
| P04 | Negative publisher confirmation | PASS |
| P05 | Returned message handling | PASS |
| P06 | Messaging connection failure | PASS |
| P07 | Publisher confirmation timeout | PASS |

### RegistrationWorkflowConsumerTest

| ID | Test Scenario | Result |
|---|---|---|
| C01 | Valid registration request | PASS |
| C02 | Valid drop request | PASS |
| C03 | Invalid student ID | PASS |
| C04 | Missing course ID | PASS |
| C05 | Invalid registration action | PASS |
| C06 | Null message validation | PASS |
| C07 | Workflow exception propagation | PASS |

## RabbitMQ Integration Testing

| ID | Test Scenario | Result |
|---|---|---|
| IT01 | Real REGISTER message transmission | PASS |
| IT02 | Real DROP message transmission | PASS |
| IT03 | Unroutable message detection | PASS |
| IT04 | Invalid message routed to DLQ | PASS |

Integration tests use a real RabbitMQ broker
and an isolated virtual host.

## Manual Messaging Validation

The messaging demo was used to validate:

- RabbitMQ connection
- Queue and exchange configuration
- Routing key and binding configuration
- Successful message processing
- Consumer acknowledgement configuration
- Retry mechanism
- Dead Letter Queue routing
- Docker Compose health status

The retry scenario demonstrated three processing
attempts: one initial attempt and two retries.

## Test Summary

| Test Category | Total | Passed | Failed |
|---|---:|---:|---:|
| Producer Unit Tests | 7 | 7 | 0 |
| Consumer Unit Tests | 7 | 7 | 0 |
| RabbitMQ Integration Tests | 4 | 4 | 0 |
| Total | 18 | 18 | 0 |

Pass rate: 100%

## Screenshot Evidence

Messaging validation screenshots are stored in:

docs/screenshots/messaging/

The screenshots document the RabbitMQ configuration,
message processing, retry behavior, dead letter queue,
Docker Compose status and JUnit execution results.

## Limitations

The messaging infrastructure has been tested
independently of the complete application.

The current demonstration uses simulated
business operations.

Real SOAP API integration, Hibernate workflow
integration and full end-to-end testing remain pending.
