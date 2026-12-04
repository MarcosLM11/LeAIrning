package dev.marcos.ingestionservice.ingestion;

import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class IngestionPublisher {

    public static final String TOPIC = "leairning.ingestion.events.v1";
    public static final String PROGRESS_TOPIC = "leairning.ingestion.progress.v1";

    private final KafkaTemplate<String, String> kafka;
    private final JsonMapper mapper;

    public void publish(UUID sourceId, Object event) {
        kafka.send(TOPIC, sourceId.toString(), json(event)).join();
    }

    public void publishProgress(UUID sourceId, Object event) {
        kafka.send(PROGRESS_TOPIC, sourceId.toString(), json(event));
    }

    private String json(Object event) {
        var node = (ObjectNode) mapper.valueToTree(event);
        node.put("type", event.getClass().getSimpleName());
        return mapper.writeValueAsString(node);
    }
}
