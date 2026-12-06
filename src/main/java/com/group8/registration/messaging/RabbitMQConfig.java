
package com.group8.registration.messaging;

import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.util.List;
import org.springframework.boot.rabbitmq.autoconfigure.RabbitListenerRetrySettingsCustomizer;
import org.springframework.dao.TransientDataAccessException;

@Configuration
public class RabbitMQConfig {

    public static final String QUEUE = "registration.queue";
    public static final String EXCHANGE = "registration.exchange";
    public static final String ROUTING_KEY = "registration.request";

    public static final String DLQ = "registration.dlq";
    public static final String DLX = "registration.dlx";
    public static final String DEAD_ROUTING_KEY = "registration.failed";

    @Bean
    public Queue registrationQueue() {
        return new Queue(QUEUE, true);
    }

    @Bean
    public DirectExchange registrationExchange() {
        return new DirectExchange(EXCHANGE);
    }

    @Bean
    public Binding registrationBinding(
            @Qualifier("registrationQueue") Queue queue,
            @Qualifier("registrationExchange") DirectExchange exchange) {

        return BindingBuilder
                .bind(queue)
                .to(exchange)
                .with(ROUTING_KEY);
    }

    @Bean
    public Queue deadLetterQueue() {
        return new Queue(DLQ, true);
    }

    @Bean
    public DirectExchange deadLetterExchange() {
        return new DirectExchange(DLX);
    }

    @Bean
    public Binding deadLetterBinding(
            @Qualifier("deadLetterQueue") Queue queue,
            @Qualifier("deadLetterExchange") DirectExchange exchange) {

        return BindingBuilder
                .bind(queue)
                .to(exchange)
                .with(DEAD_ROUTING_KEY);
    }

    @Bean
public JacksonJsonMessageConverter messageConverter() {
    return new JacksonJsonMessageConverter(
            "com.group8.registration.messaging"
    );
}

    @Bean
    public RabbitListenerRetrySettingsCustomizer retryCustomizer() {
    return settings -> settings.setExceptionIncludes(
        List.of(TransientDataAccessException.class)
    );
}
}
