package com.onlinestore.auth.service.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

@ExtendWith(MockitoExtension.class)
class AuthEventPublisherTest {

    private static final String TOPIC = "user-registered";
    private static final String KEY = "42";
    private static final String PAYLOAD = "{\"userId\":42}";

    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;
    @Mock
    private OutboxEventRepository outboxEventRepository;
    @InjectMocks
    private AuthEventPublisher publisher;

    @Test
    void publishUserRegistered_whenSendSucceeds_deletesEvent() {
        OutboxEventEntity event = event();
        when(outboxEventRepository.findAll()).thenReturn(List.of(event));
        when(kafkaTemplate.send(TOPIC, KEY, PAYLOAD))
                .thenReturn(CompletableFuture.completedFuture(null));

        publisher.publishUserRegistered();

        verify(outboxEventRepository).delete(event);
    }

    @Test
    void publishUserRegistered_whenSendFails_incrementsAttempts() {
        OutboxEventEntity event = event();
        when(outboxEventRepository.findAll()).thenReturn(List.of(event));
        when(kafkaTemplate.send(TOPIC, KEY, PAYLOAD))
                .thenReturn(CompletableFuture.failedFuture(new RuntimeException("broker down")));

        publisher.publishUserRegistered();

        assertThat(event.getAttempts()).isEqualTo(1);
        verify(outboxEventRepository, never()).delete(event);
    }

    private static OutboxEventEntity event() {
        OutboxEventEntity event = new OutboxEventEntity();
        event.setMessageKey(KEY);
        event.setPayload(PAYLOAD);
        return event;
    }
}
