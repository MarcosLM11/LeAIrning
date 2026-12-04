package dev.marcos.sourceservice;

import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.nio.charset.StandardCharsets;

@Component
@RequiredArgsConstructor
public class OutboxRelay {

    private final OutboxRepository outbox;
    private final KafkaTemplate<String, String> kafka;

    @Scheduled(fixedDelay = 1000)
    public void publishPending() {
        for (var event : outbox.findTop100ByOrderByCreatedAt()) {
            var record = new ProducerRecord<>(event.getTopic(), event.getMessageKey(), event.getPayload());
            record.headers().add("ce_type", event.getType().getBytes(StandardCharsets.UTF_8));
            kafka.send(record).join();
            outbox.delete(event);
        }
    }
}
