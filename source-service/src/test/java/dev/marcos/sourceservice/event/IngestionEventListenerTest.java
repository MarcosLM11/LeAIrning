package dev.marcos.sourceservice.event;

import dev.marcos.sourceservice.source.SourceService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.json.JsonMapper;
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
        return new ConsumerRecord<>(KafkaConfig.INGESTION_TOPIC, 0, 0, id.toString(), """
                {"type":"%s","sourceId":"%s","reason":"broken"}
                """.formatted(type, id));
    }
}
