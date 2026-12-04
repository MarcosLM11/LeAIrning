package dev.marcos.notebookservice.outbox;

import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OutboxRelay {

    private final OutboxRepository outbox;
    private final KafkaTemplate<String, String> kafka;

    @Scheduled(fixedDelay = 1000)
    public void publishPending() {
        for (var event : outbox.findTop100ByOrderByCreatedAt()) {
            kafka.send(event.getTopic(), event.getMessageKey(), event.getPayload()).join();
            outbox.delete(event);
        }
    }
}
