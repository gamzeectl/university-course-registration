
package com.group8.registration.service;

public interface RegistrationWorkflow {

    void registerCourse(
            Long requestId,
            Long studentId,
            Long courseId
    );

    void dropCourse(
            Long requestId,
            Long studentId,
            Long courseId
    );
}
