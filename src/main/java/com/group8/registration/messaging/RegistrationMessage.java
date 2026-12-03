
package com.group8.registration.messaging;

import java.io.Serializable;

public record RegistrationMessage(
        Long requestId,
        Long studentId,
        Long courseId,
        String action
) implements Serializable {
}
