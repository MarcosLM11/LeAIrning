package dev.marcos.ingestionservice;

import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class IngestionPublisher {

    public static final String TOPIC = "leairning.ingestion.events.v1";

    private final KafkaTemplate<String, Object> kafka;

    public void publish(UUID sourceId, Object event) {
        var record = new ProducerRecord<String, Object>(TOPIC, sourceId.toString(), event);
        record.headers().add("ce_type", event.getClass().getSimpleName().getBytes(StandardCharsets.UTF_8));
        kafka.send(record).join();
    }
}
