package com.group8.registration.soap;
import com.group8.registration.messaging.RegistrationMessage;
import com.group8.registration.messaging.RegistrationProducer;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
@Component
@Profile("!demo")
public class RabbitRegistrationPublisher implements Ports.RegistrationPublisher {
    private final RegistrationProducer producer;
    public RabbitRegistrationPublisher(RegistrationProducer producer) { this.producer=producer; }
    @Override public void publish(Ports.RegistrationCommand command) {
        producer.sendMessage(new RegistrationMessage(Long.valueOf(command.requestId()), Long.valueOf(command.studentId()), Long.valueOf(command.courseId()), command.action()));
    }
}
