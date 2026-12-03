
package com.group8.registration.messaging;

import com.group8.registration.service.RegistrationWorkflow;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
@Profile("!messaging-demo")
public class RegistrationWorkflowConsumer {

    private final RegistrationWorkflow workflow;

    public RegistrationWorkflowConsumer(
            RegistrationWorkflow workflow) {
        this.workflow = workflow;
    }

    @RabbitListener(
        queues = RabbitMQConfig.QUEUE,
        ackMode = "AUTO"
    )
    public void receiveMessage(RegistrationMessage message) {

        if (message == null ||
            message.requestId() == null ||
            message.studentId() == null ||
            message.courseId() == null ||
            message.requestId() <= 0 ||
            message.studentId() <= 0 ||
            message.courseId() <= 0) {

            throw new AmqpRejectAndDontRequeueException(
                "Invalid registration information"
            );
        }

        if ("REGISTER".equals(message.action())) {

            workflow.registerCourse(
                message.requestId(),
                message.studentId(),
                message.courseId()
            );

        } else if ("DROP".equals(message.action())) {

            workflow.dropCourse(
                message.requestId(),
                message.studentId(),
                message.courseId()
            );

        } else {

            throw new AmqpRejectAndDontRequeueException(
                "Invalid registration action"
            );
        }

        System.out.println(
            "Request processed: " + message.requestId()
        );
    }
}
