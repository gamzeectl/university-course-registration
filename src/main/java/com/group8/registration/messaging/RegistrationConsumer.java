
package com.group8.registration.messaging;

import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.dao.TransientDataAccessResourceException;

@Service
@Profile("messaging-demo")
public class RegistrationConsumer {

    @RabbitListener(
        queues = RabbitMQConfig.QUEUE,
        ackMode = "AUTO"
    )
    public void receiveMessage(RegistrationMessage message) {

        if (message.requestId() == null ||
            message.studentId() == null ||
            message.courseId() == null ||
            message.requestId() <= 0 ||
            message.studentId() <= 0 ||
            message.courseId() <= 0) {

            throw new AmqpRejectAndDontRequeueException(
                "Invalid registration information"
            );
        }

        if (!"REGISTER".equals(message.action()) &&
            !"DROP".equals(message.action())) {

            throw new AmqpRejectAndDontRequeueException(
                "Invalid registration action"
            );
        }

        if (message.requestId() == 1003L) {
        System.out.println("Processing attempt: " + message.requestId());

        throw new TransientDataAccessResourceException(
        "Simulated temporary database error"
            );
        }

        System.out.println("Message received from RabbitMQ!");
        System.out.println("Request ID: " + message.requestId());
        System.out.println("Student ID: " + message.studentId());
        System.out.println("Course ID: " + message.courseId());
        System.out.println("Action: " + message.action());
        System.out.println("Demo processing completed.");
    }
}
