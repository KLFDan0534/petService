package com.pet.config;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class RabbitMQConfigTest {
    @Test
    void everyDeadLetterRouteHasAMatchingQueueBinding() {
        try (var context = new AnnotationConfigApplicationContext(RabbitMQConfig.class)) {
            var bindings = context.getBeansOfType(Binding.class).values();
            for (Queue queue : context.getBeansOfType(Queue.class).values()) {
                var args = queue.getArguments();
                var key = args.get("x-dead-letter-routing-key");
                if (key != null) {
                    assertThat(bindings).as(queue.getName())
                        .extracting(Binding::getExchange, Binding::getRoutingKey, Binding::getDestination)
                        .contains(tuple(args.get("x-dead-letter-exchange"), key, key));
                }
            }
        }
    }
}
