package dev.marcos.sourceservice;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.json.JsonMapper;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class IngestionEventListenerTest {

    private final UUID id = UUID.randomUUID();

    @Mock
    private SourceService service;

    @Test
    void marksFailedSource() {
        listener().onIngestionEvent(event("IngestionFailed"));

        verify(service).ingestionFailed(id);
    }

    @Test
    void ignoresOtherEventTypes() {
        listener().onIngestionEvent(event("IngestionStarted"));

        verifyNoInteractions(service);
    }

    private IngestionEventListener listener() {
        return new IngestionEventListener(service, JsonMapper.builder().build());
    }

    private ConsumerRecord<String, String> event(String type) {
        var record = new ConsumerRecord<>(KafkaConfig.INGESTION_TOPIC, 0, 0, id.toString(), """
                {"sourceId":"%s","reason":"broken"}
                """.formatted(id));
        record.headers().add("ce_type", type.getBytes(StandardCharsets.UTF_8));
        return record;
    }
}
