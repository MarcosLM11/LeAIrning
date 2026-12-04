package dev.marcos.ingestionservice;

import dev.marcos.ingestionservice.EventDTOs.SourceRegistered;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class IngestionListener {

    public static final String SOURCE_TOPIC = "leairning.source.events.v1";

    private final IngestionService service;
    private final IngestionPublisher publisher;

    @KafkaListener(topics = SOURCE_TOPIC)
    public void onSourceRegistered(SourceRegistered event) {
        publisher.publish(event.sourceId(), service.ingest(event));
    }
}
