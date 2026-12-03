
package com.group8.registration.messaging;

import com.group8.registration.service.RegistrationWorkflow;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RegistrationWorkflowConsumerTest {

    private RegistrationWorkflow workflow;
    private RegistrationWorkflowConsumer consumer;

    @BeforeEach
    void setUp() {
        workflow = mock(RegistrationWorkflow.class);
        consumer = new RegistrationWorkflowConsumer(workflow);
    }

    @Test
    void testRegisterCourse() {

        RegistrationMessage message =
                new RegistrationMessage(1L, 15L, 3L, "REGISTER");

        consumer.receiveMessage(message);

        verify(workflow).registerCourse(1L, 15L, 3L);
        verifyNoMoreInteractions(workflow);
    }

    @Test
    void testDropCourse() {

        RegistrationMessage message =
                new RegistrationMessage(2L, 15L, 3L, "DROP");

        consumer.receiveMessage(message);

        verify(workflow).dropCourse(2L, 15L, 3L);
        verifyNoMoreInteractions(workflow);
    }

    @Test
    void testInvalidStudentId() {

        RegistrationMessage message =
                new RegistrationMessage(3L, -5L, 3L, "REGISTER");

        assertThrows(
                AmqpRejectAndDontRequeueException.class,
                () -> consumer.receiveMessage(message)
        );

        verifyNoInteractions(workflow);
    }

    @Test
    void testMissingCourseId() {

        RegistrationMessage message =
                new RegistrationMessage(4L, 15L, null, "REGISTER");

        assertThrows(
                AmqpRejectAndDontRequeueException.class,
                () -> consumer.receiveMessage(message)
        );

        verifyNoInteractions(workflow);
    }

    @Test
    void testInvalidAction() {

        RegistrationMessage message =
                new RegistrationMessage(5L, 15L, 3L, "DELETE");

        assertThrows(
                AmqpRejectAndDontRequeueException.class,
                () -> consumer.receiveMessage(message)
        );

        verifyNoInteractions(workflow);
    }

    @Test
    void testNullMessage() {

        assertThrows(
                AmqpRejectAndDontRequeueException.class,
                () -> consumer.receiveMessage(null)
        );

        verifyNoInteractions(workflow);
    }

    @Test
    void testWorkflowFailure() {

        RegistrationMessage message =
                new RegistrationMessage(6L, 15L, 3L, "REGISTER");

        doThrow(new IllegalStateException("Database error"))
                .when(workflow)
                .registerCourse(6L, 15L, 3L);

        assertThrows(
                IllegalStateException.class,
                () -> consumer.receiveMessage(message)
        );

        verify(workflow).registerCourse(6L, 15L, 3L);
    }
}
