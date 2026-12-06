# Data layer development

Use Java 21 and run the commands from the repository root. In PowerShell, set
local development passwords and start the database and broker.

```powershell
$env:DB_PASSWORD = 'replace-with-a-local-db-password'
$env:RABBITMQ_PASSWORD = 'replace-with-a-local-broker-password'
docker compose up -d postgres rabbitmq
.\mvnw.cmd spring-boot:run
```

Open the UI at `http://localhost:8080/` or import the WSDL from
`http://localhost:8080/ws/registration.wsdl` into SoapUI. Use the request
examples from the `feature/soap-api` branch with this endpoint. Keep the
Compose volumes to retain data after a restart. The server uses
`DB_URL`, `DB_USER`, `DB_PASSWORD`, and optionally `DB_DDL_AUTO` for an
external PostgreSQL instance.

- `students` and `courses` retain the numeric IDs supplied by the existing SOAP client.
- `registration_requests` stores the database-generated request ID, student, course,
  action and status. A pending row also serves as the durable publish queue.
- `enrollments` holds one active row per student and course. Dropping a course
  removes that row and keeps the request history. Available seats are derived
  from the active enrollments.
- SOAP returns `QUEUED` after committing the request. The dispatcher publishes it
  with Gamze's existing RabbitMQ producer. Requests still pending after 30
  seconds become eligible for publication again. The consumer locks the request
  and course, then updates the enrollment and status in a single transaction.
  A redelivered request that already reached a final status has no further effect.

Run `.\mvnw.cmd test` for the default suite. `HibernateRegistrationTest` uses the
SOAP route and the real Hibernate workflow with an isolated H2 database. To
run those same scenarios against PostgreSQL, supply Spring datasource overrides
for a dedicated, disposable test database. The test configuration creates and
drops its tables.
