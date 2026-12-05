# Shared API contract (proposal; agree as a team)
## Flow
UI / SoapUI → SOAP endpoint → ApiService → Catalog (Hibernate) for student/course reads and writes. RegisterCourse → RegistrationPublisher (RabbitMQ) → consumer → Hibernate transaction for enrollment → GetRegistration reads persisted outcome.

## Mehmet Ege: Catalog
Implement `Ports.Catalog` as a Spring bean under the integration profile. Persist students (studentId PK), courses (courseId PK, capacity, enrolled), registration requests (requestId PK, studentId, courseId, status, message), and unique enrollments (studentId + courseId). Use unique constraints and atomic transactions; create methods return false on duplicate only, not general database failure. Course capacity and duplicate enrollment must be decided transactionally by the consumer, not by the API. A duplicate delivery of the same requestId must not increment enrollment again. Return final persisted status via registration(requestId). No real Hibernate adapter is included.

## Gamze: RegistrationPublisher
Implement `Ports.RegistrationPublisher` as a Spring bean under integration profile. Proposed exchange `registration.exchange`, routing key `registration.requested`, durable queue `registration.requests`. Agree these names with team. JSON message example:
```json
{"requestId":"550e8400-e29b-41d4-a716-446655440000","studentId":"S100","courseId":"SENG315"}
```
Use publisher confirms (and mandatory routing / returned-message handling); return normally only after accepted/routed. Throw if publish fails or confirmation cannot be obtained. Consumer should persist a QUEUED or terminal registration and acknowledge only after database commit; handle duplicates by requestId and unique enrollment. Until consumer creates the record, GetRegistration may return NOT_FOUND (retry same requestId). For production, consider transactional outbox and client idempotency key to handle uncertain publication and retries; these are not implemented in this API starter. Never resubmit blindly after an uncertain publish. No real RabbitMQ adapter is included.

## Shared responsibilities
UI should call SOAP using server-side proxy or configured CORS, not bypass SOAP. Show queued separately from enrolled. Deploy the integrated app with HTTPS and environment-based credentials. Demo profile is not suitable for real student data, has no authentication and loses records at restart. All three members must test the integrated deployment.
