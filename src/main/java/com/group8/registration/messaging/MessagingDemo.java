
package com.group8.registration.messaging;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("messaging-demo")
public class MessagingDemo implements CommandLineRunner {

    private final RegistrationProducer producer;

    public MessagingDemo(RegistrationProducer producer) {
        this.producer = producer;
    }

    @Override
    public void run(String... args) {

        RegistrationMessage validMessage =
                new RegistrationMessage(
                        1001L,
                        15L,
                        3L,
                        "REGISTER"
                );

        RegistrationMessage invalidMessage =
                new RegistrationMessage(
                        1002L,
                        -5L,
                        3L,
                        "REGISTER"
                );

        producer.sendMessage(validMessage);
        System.out.println("Valid test message sent!");

        producer.sendMessage(invalidMessage);
        System.out.println("Invalid test message sent!");

        RegistrationMessage retryMessage =
        new RegistrationMessage(
                1003L,
                15L,
                3L,
                "REGISTER"
        );

        producer.sendMessage(retryMessage);

        System.out.println("Retry test message sent!");
    }
}
