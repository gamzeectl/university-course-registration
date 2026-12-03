
package com.group8.registration.messaging;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.AmqpException;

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

    @Test
    void testRegisterMessage() {

        RegistrationMessage message =
                new RegistrationMessage(
                        1L, 101L, 3L, "REGISTER"
                );

        producer.sendMessage(message);

        verify(rabbitTemplate).convertAndSend(
                RabbitMQConfig.EXCHANGE,
                RabbitMQConfig.ROUTING_KEY,
                message
        );
    }

    @Test
    void testDropMessage() {

        RegistrationMessage message =
                new RegistrationMessage(
                        2L, 101L, 3L, "DROP"
                );

        producer.sendMessage(message);

        verify(rabbitTemplate).convertAndSend(
                RabbitMQConfig.EXCHANGE,
                RabbitMQConfig.ROUTING_KEY,
                message
        );
    }

    @Test
    void testMultipleMessages() {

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
                RabbitMQConfig.EXCHANGE,
                RabbitMQConfig.ROUTING_KEY,
                first
        );

        verify(rabbitTemplate).convertAndSend(
                RabbitMQConfig.EXCHANGE,
                RabbitMQConfig.ROUTING_KEY,
                second
        );

        verifyNoMoreInteractions(rabbitTemplate);
    }

    @Test
    void testMessagingFailure() {

        RegistrationMessage message =
                new RegistrationMessage(
                        5L, 101L, 3L, "REGISTER"
                );

        doThrow(new AmqpException("RabbitMQ unavailable"))
                .when(rabbitTemplate)
                .convertAndSend(
                        RabbitMQConfig.EXCHANGE,
                        RabbitMQConfig.ROUTING_KEY,
                        message
                );

        assertThrows(
                AmqpException.class,
                () -> producer.sendMessage(message)
        );
    }
}
