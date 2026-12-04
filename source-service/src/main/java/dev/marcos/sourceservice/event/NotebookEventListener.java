package dev.marcos.sourceservice.event;

import dev.marcos.sourceservice.event.EventDTOs.NotebookEvent;
import dev.marcos.sourceservice.source.SourceService;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
public class NotebookEventListener {

    private final SourceService service;
    private final JsonMapper mapper;

    @KafkaListener(topics = KafkaConfig.NOTEBOOK_TOPIC)
    public void onNotebookEvent(ConsumerRecord<String, String> record) {
        var event = mapper.readValue(record.value(), NotebookEvent.class);

        if ("NotebookDeleted".equals(event.type())) {
            service.notebookDeleted(event.notebookId(), event.ownerId());
        }
    }
}
