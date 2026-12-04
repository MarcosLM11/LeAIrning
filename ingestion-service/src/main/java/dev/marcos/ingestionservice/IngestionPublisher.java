package dev.marcos.ingestionservice;

import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class IngestionPublisher {

    public static final String TOPIC = "leairning.ingestion.events.v1";

    private final KafkaTemplate<String, String> kafka;
    private final JsonMapper mapper;

    public void publish(UUID sourceId, Object event) {
        var record = new ProducerRecord<>(TOPIC, sourceId.toString(), mapper.writeValueAsString(event));
        record.headers().add("ce_type", event.getClass().getSimpleName().getBytes(StandardCharsets.UTF_8));
        kafka.send(record).join();
    }
}
