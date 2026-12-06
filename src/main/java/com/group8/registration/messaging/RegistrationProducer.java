
package com.group8.registration.messaging;

import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Service
public class RegistrationProducer {

    private final RabbitTemplate rabbitTemplate;

    public RegistrationProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void sendMessage(RegistrationMessage message) {

        CorrelationData correlationData =
                new CorrelationData(UUID.randomUUID().toString());

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE,
                RabbitMQConfig.ROUTING_KEY,
                message,
                correlationData
        );

        try {

            CorrelationData.Confirm confirm =
                    correlationData.getFuture()
                            .get(5, TimeUnit.SECONDS);

            if (correlationData.getReturned() != null) {

                throw new AmqpException(
                        "Message could not be routed: "
                                + correlationData.getReturned()
                                .getReplyText()
                );
            }

            if (!confirm.ack()) {

                throw new AmqpException(
                        "RabbitMQ rejected message: "
                                + confirm.reason()
                );
            }

            System.out.println(
                    "Publisher confirmed request: "
                            + message.requestId()
            );

        } catch (TimeoutException e) {

            throw new AmqpException(
                    "Publisher confirmation timed out", e
            );

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new AmqpException(
                    "Publisher confirmation interrupted", e
            );

        } catch (ExecutionException e) {

            throw new AmqpException(
                    "Publisher confirmation failed", e
            );
        }
    }
}
