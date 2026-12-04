package dev.marcos.sourceservice.event;

import dev.marcos.sourceservice.source.SourceService;
import dev.marcos.sourceservice.event.EventDTOs.IngestionResult;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
public class IngestionEventListener {

    private final SourceService service;
    private final JsonMapper mapper;

    @KafkaListener(topics = KafkaConfig.INGESTION_TOPIC)
    public void onIngestionEvent(ConsumerRecord<String, String> record) {
        var result = mapper.readValue(record.value(), IngestionResult.class);
        switch (String.valueOf(result.type())) {
            case "DocumentParsed" -> service.documentParsed(result.sourceId());
            case "IngestionFailed" -> service.ingestionFailed(result.sourceId());
            default -> {
                // Other event types are not for this service.
            }
        }
    }
}
