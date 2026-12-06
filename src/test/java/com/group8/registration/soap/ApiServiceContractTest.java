package com.group8.registration.soap;

import org.junit.jupiter.api.Test;

/** Runs the same service-level checks as the dependency-free Java harness. */
class ApiServiceContractTest {
    @Test void studentAndCourseOperations() { ApiServiceContractChecks.studentAndCourseOperations(); }
    @Test void validation() { ApiServiceContractChecks.validation(); }
    @Test void registrationOperations() { ApiServiceContractChecks.registrationOperations(); }
    @Test void unknownEntitiesCannotQueueRequests() { ApiServiceContractChecks.unknownEntitiesCannotQueueRequests(); }
}
