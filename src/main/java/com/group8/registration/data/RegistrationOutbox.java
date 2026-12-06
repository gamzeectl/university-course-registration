package com.group8.registration.data;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.group8.registration.soap.Ports.RegistrationPublisher;

@Component
@EnableScheduling
@Profile("!messaging-demo")
@ConditionalOnProperty(name = "registration.outbox.enabled", matchIfMissing = true)
class RegistrationOutbox {
    private static final Logger log = LoggerFactory.getLogger(RegistrationOutbox.class);
    private final RegistrationDispatch dispatch;
    private final RegistrationPublisher publisher;

    RegistrationOutbox(RegistrationDispatch dispatch, RegistrationPublisher publisher) {
        this.dispatch = dispatch;
        this.publisher = publisher;
    }

    @Scheduled(fixedDelay = 1000)
    void publishPending() {
        for (Long id : dispatch.dueRequests()) {
            var command = dispatch.claim(id);
            if (command != null) {
                try {
                    publisher.publish(command);
                } catch (RuntimeException exception) {
                    log.warn("Registration request {} will be retried", id, exception);
                    return;
                }
            }
        }
    }
}
