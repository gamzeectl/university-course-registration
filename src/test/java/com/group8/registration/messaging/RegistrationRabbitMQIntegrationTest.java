
package com.group8.registration.messaging;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.MessageListener;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.rabbit.listener.SimpleMessageListenerContainer;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(
        named = "RUN_RABBITMQ_IT",
        matches = "true"
)
class RegistrationRabbitMQIntegrationTest {

    private CachingConnectionFactory connectionFactory;
    private RabbitTemplate rabbitTemplate;
    private RabbitAdmin admin;
    private RegistrationProducer producer;
    private RabbitMQConfig config;

    @BeforeEach
    void setUp() {

        connectionFactory =
                new CachingConnectionFactory("127.0.0.1", 5672);

        connectionFactory.setUsername("group8");

        connectionFactory.setPassword(
                System.getenv("RABBITMQ_PASSWORD")
        );

        connectionFactory.setVirtualHost("registration-it");

        connectionFactory.setPublisherConfirmType(
                CachingConnectionFactory.ConfirmType.CORRELATED
        );

        connectionFactory.setPublisherReturns(true);

        config = new RabbitMQConfig();

        rabbitTemplate = new RabbitTemplate(connectionFactory);

        rabbitTemplate.setMessageConverter(
                config.messageConverter()
        );

        rabbitTemplate.setMandatory(true);

        admin = new RabbitAdmin(connectionFactory);

        admin.declareQueue(config.registrationQueue());
        admin.declareExchange(config.registrationExchange());

        admin.declareBinding(
                config.registrationBinding(
                        config.registrationQueue(),
                        config.registrationExchange()
                )
        );

        admin.declareQueue(config.deadLetterQueue());
        admin.declareExchange(config.deadLetterExchange());

        admin.declareBinding(
                config.deadLetterBinding(
                        config.deadLetterQueue(),
                        config.deadLetterExchange()
                )
        );

        admin.purgeQueue(RabbitMQConfig.QUEUE, false);
        admin.purgeQueue(RabbitMQConfig.DLQ, false);

        producer = new RegistrationProducer(rabbitTemplate);
    }

    @AfterEach
    void tearDown() {

        if (connectionFactory != null) {
            connectionFactory.destroy();
        }
    }

    @Test
    void testRealRegisterMessage() {

        RegistrationMessage sent =
                new RegistrationMessage(
                        2001L, 101L, 1L, "REGISTER"
                );

        producer.sendMessage(sent);

        Object received = rabbitTemplate.receiveAndConvert(
                RabbitMQConfig.QUEUE,
                5000
        );

        assertNotNull(received);
        assertEquals(sent, received);

        System.out.println("PASS: Real REGISTER message");
    }

    @Test
    void testRealDropMessage() {

        RegistrationMessage sent =
                new RegistrationMessage(
                        2002L, 101L, 1L, "DROP"
                );

        producer.sendMessage(sent);

        Object received = rabbitTemplate.receiveAndConvert(
                RabbitMQConfig.QUEUE,
                5000
        );

        assertNotNull(received);
        assertEquals(sent, received);

        System.out.println("PASS: Real DROP message");
    }

    @Test
    void testUnroutableMessage() {

        var binding = config.registrationBinding(
                config.registrationQueue(),
                config.registrationExchange()
        );

        admin.removeBinding(binding);

        try {

            RegistrationMessage message =
                    new RegistrationMessage(
                            2003L, 101L, 1L, "REGISTER"
                    );

            AmqpException exception = assertThrows(
                    AmqpException.class,
                    () -> producer.sendMessage(message)
            );

            assertTrue(
                    exception.getMessage().contains("NO_ROUTE")
            );

            System.out.println("PASS: Unroutable message");

        } finally {

            admin.declareBinding(binding);
        }
    }

    @Test
    void testInvalidMessageGoesToDLQ() {

        RegistrationConsumer consumer =
                new RegistrationConsumer();

        SimpleMessageListenerContainer container =
                new SimpleMessageListenerContainer(
                        connectionFactory
                );

        container.setQueueNames(RabbitMQConfig.QUEUE);
        container.setDefaultRequeueRejected(false);

        container.setMessageListener(
                (MessageListener) message -> {

                    RegistrationMessage converted =
                            (RegistrationMessage)
                                    config.messageConverter()
                                            .fromMessage(message);

                    consumer.receiveMessage(converted);
                }
        );

        try {

            container.start();

            RegistrationMessage invalid =
                    new RegistrationMessage(
                            2004L, -5L, 1L, "REGISTER"
                    );

            producer.sendMessage(invalid);

            Object received = rabbitTemplate.receiveAndConvert(
                    RabbitMQConfig.DLQ,
                    10000
            );

            assertNotNull(received);
            assertEquals(invalid, received);

            System.out.println("PASS: Invalid message in DLQ");

        } finally {

            container.stop();
        }
    }
}
