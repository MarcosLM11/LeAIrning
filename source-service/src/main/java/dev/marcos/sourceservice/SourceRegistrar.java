package dev.marcos.sourceservice;

import dev.marcos.sourceservice.EventDTOs.SourceRegistered;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;
import java.time.Instant;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class SourceRegistrar {

    private final SourceRepository repository;
    private final OutboxRepository outbox;
    private final JsonMapper mapper;

    @Transactional
    public void register(Source source) {
        var changed = repository.changeStatus(
                source.getId(), SourceStatus.REGISTERED, Set.of(SourceStatus.PENDING_UPLOAD), Instant.now()
        );

        if (changed == 0) {
            return;
        }

        var event = new SourceRegistered(source.getId(), source.getNotebookId(), source.getContentType());
        outbox.save(OutboxEvent.builder()
                .topic(KafkaConfig.SOURCE_TOPIC)
                .messageKey(source.getId().toString())
                .type(SourceRegistered.class.getSimpleName())
                .payload(mapper.writeValueAsString(event))
                .build());
    }
}
