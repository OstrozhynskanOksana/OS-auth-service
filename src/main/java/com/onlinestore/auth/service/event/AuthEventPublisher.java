package com.onlinestore.auth.service.event;

import jakarta.transaction.Transactional;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class AuthEventPublisher {

    private static final String USER_REGISTERED_TOPIC = "user-registered";

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final OutboxEventRepository outboxEventRepository;

    @Transactional
    public void publishUserRegistered() {
        List<OutboxEventEntity> events = outboxEventRepository.findAll();

        for (OutboxEventEntity event : events) {
            try {
                kafkaTemplate.send(USER_REGISTERED_TOPIC, event.getMessageKey(), event.getPayload())
                        .get(30, TimeUnit.SECONDS);
                outboxEventRepository.delete(event);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                return;
            } catch (ExecutionException | TimeoutException exception) {
                event.setAttempts(event.getAttempts() + 1);
                log.error("Failed to publish outbox event id={}, attempt={}",
                        event.getId(), event.getAttempts(), exception);
            }


        }


    }
}
