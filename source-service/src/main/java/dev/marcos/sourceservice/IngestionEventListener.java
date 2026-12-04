package dev.marcos.sourceservice;

import dev.marcos.sourceservice.EventDTOs.IngestionResult;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class IngestionEventListener {

    private final SourceService service;
    private final JsonMapper mapper;

    @KafkaListener(topics = KafkaConfig.INGESTION_TOPIC)
    public void onIngestionEvent(ConsumerRecord<String, String> record) {
        var header = record.headers().lastHeader("ce_type");
        var type = header == null ? "" : new String(header.value(), StandardCharsets.UTF_8);
        switch (type) {
            case "DocumentParsed" -> service.documentParsed(sourceId(record));
            case "IngestionFailed" -> service.ingestionFailed(sourceId(record));
            default -> {
                // Other event types are not for this service.
            }
        }
    }

    private UUID sourceId(ConsumerRecord<String, String> record) {
        return mapper.readValue(record.value(), IngestionResult.class).sourceId();
    }
}
