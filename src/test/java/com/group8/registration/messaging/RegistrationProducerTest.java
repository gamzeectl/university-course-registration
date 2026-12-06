
package com.group8.registration.messaging;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.ReturnedMessage;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RegistrationProducerTest {

    private RabbitTemplate rabbitTemplate;
    private RegistrationProducer producer;

    @BeforeEach
    void setUp() {

        rabbitTemplate = mock(RabbitTemplate.class);
        producer = new RegistrationProducer(rabbitTemplate);
    }

    private void mockConfirmation(boolean ack, String reason) {

        doAnswer(invocation -> {

            CorrelationData data = invocation.getArgument(3);

            data.getFuture().complete(
                    new CorrelationData.Confirm(ack, reason)
            );

            return null;

        }).when(rabbitTemplate).convertAndSend(
                eq(RabbitMQConfig.EXCHANGE),
                eq(RabbitMQConfig.ROUTING_KEY),
                any(RegistrationMessage.class),
                any(CorrelationData.class)
        );
    }

    @Test
    void testRegisterMessage() {

        mockConfirmation(true, null);

        RegistrationMessage message =
                new RegistrationMessage(
                        1L, 101L, 3L, "REGISTER"
                );

        assertDoesNotThrow(
                () -> producer.sendMessage(message)
        );

        verify(rabbitTemplate).convertAndSend(
                eq(RabbitMQConfig.EXCHANGE),
                eq(RabbitMQConfig.ROUTING_KEY),
                eq(message),
                any(CorrelationData.class)
        );
    }

    @Test
    void testDropMessage() {

        mockConfirmation(true, null);

        RegistrationMessage message =
                new RegistrationMessage(
                        2L, 101L, 3L, "DROP"
                );

        assertDoesNotThrow(
                () -> producer.sendMessage(message)
        );

        verify(rabbitTemplate).convertAndSend(
                eq(RabbitMQConfig.EXCHANGE),
                eq(RabbitMQConfig.ROUTING_KEY),
                eq(message),
                any(CorrelationData.class)
        );
    }

    @Test
    void testMultipleMessages() {

        mockConfirmation(true, null);

        RegistrationMessage first =
                new RegistrationMessage(
                        3L, 101L, 1L, "REGISTER"
                );

        RegistrationMessage second =
                new RegistrationMessage(
                        4L, 102L, 2L, "REGISTER"
                );

        producer.sendMessage(first);
        producer.sendMessage(second);

        verify(rabbitTemplate).convertAndSend(
                eq(RabbitMQConfig.EXCHANGE),
                eq(RabbitMQConfig.ROUTING_KEY),
                eq(first),
                any(CorrelationData.class)
        );

        verify(rabbitTemplate).convertAndSend(
                eq(RabbitMQConfig.EXCHANGE),
                eq(RabbitMQConfig.ROUTING_KEY),
                eq(second),
                any(CorrelationData.class)
        );

        verifyNoMoreInteractions(rabbitTemplate);
    }

    @Test
    void testNegativeConfirmation() {

        mockConfirmation(false, "Broker error");

        RegistrationMessage message =
                new RegistrationMessage(
                        5L, 101L, 3L, "REGISTER"
                );

        AmqpException exception = assertThrows(
                AmqpException.class,
                () -> producer.sendMessage(message)
        );

        assertTrue(
                exception.getMessage().contains("rejected")
        );
    }

    @Test
    void testReturnedMessage() {

        ReturnedMessage returnedMessage =
                mock(ReturnedMessage.class);

        when(returnedMessage.getReplyText())
                .thenReturn("NO_ROUTE");

        doAnswer(invocation -> {

            CorrelationData data = invocation.getArgument(3);

            data.setReturned(returnedMessage);

            data.getFuture().complete(
                    new CorrelationData.Confirm(true, null)
            );

            return null;

        }).when(rabbitTemplate).convertAndSend(
                eq(RabbitMQConfig.EXCHANGE),
                eq(RabbitMQConfig.ROUTING_KEY),
                any(RegistrationMessage.class),
                any(CorrelationData.class)
        );

        RegistrationMessage message =
                new RegistrationMessage(
                        6L, 101L, 3L, "REGISTER"
                );

        AmqpException exception = assertThrows(
                AmqpException.class,
                () -> producer.sendMessage(message)
        );

        assertTrue(
                exception.getMessage().contains("NO_ROUTE")
        );
    }

    @Test
    void testMessagingFailure() {

        doThrow(new AmqpException("RabbitMQ unavailable"))
                .when(rabbitTemplate).convertAndSend(
                        eq(RabbitMQConfig.EXCHANGE),
                        eq(RabbitMQConfig.ROUTING_KEY),
                        any(RegistrationMessage.class),
                        any(CorrelationData.class)
                );

        RegistrationMessage message =
                new RegistrationMessage(
                        7L, 101L, 3L, "REGISTER"
                );

        assertThrows(
                AmqpException.class,
                () -> producer.sendMessage(message)
        );
    }

    @Test
    void testConfirmationTimeout() {

        RegistrationMessage message =
                new RegistrationMessage(
                        8L, 101L, 3L, "REGISTER"
                );

        AmqpException exception = assertThrows(
                AmqpException.class,
                () -> producer.sendMessage(message)
        );

        assertTrue(
                exception.getMessage().contains("timed out")
        );
    }
}
