package com.onlinestore.auth.service.event;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class AuthEventPublisher {

    private static final String USER_REGISTERED_TOPIC = "user-registered";

    private final KafkaTemplate<String, UserRegisteredEvent> kafkaTemplate;

    @TransactionalEventListener
    public void publishUserRegistered(UserRegisteredEvent event) {
        try {
            kafkaTemplate.send(USER_REGISTERED_TOPIC, String.valueOf(event.userId()), event)
                    .whenComplete((result, exception) -> {
                        if (exception != null) {
                            log.error("Failed to publish UserRegisteredEvent for userId={}",
                                    event.userId(), exception);
                        } else {
                            log.debug("Published UserRegisteredEvent for userId={}",
                                    event.userId());
                        }
                    });
        } catch (RuntimeException runtimeException) {
            log.error("Failed to publish UserRegisteredEvent for userId={}",
                    event.userId(), runtimeException);
        }
    }
}
