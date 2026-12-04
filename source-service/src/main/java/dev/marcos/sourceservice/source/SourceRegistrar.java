package dev.marcos.sourceservice.source;

import dev.marcos.sourceservice.event.KafkaConfig;
import dev.marcos.sourceservice.outbox.OutboxEvent;
import dev.marcos.sourceservice.outbox.OutboxRepository;
import dev.marcos.sourceservice.storage.SourceStorage;
import dev.marcos.sourceservice.event.EventDTOs.SourceRegistered;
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
    private final SourceStorage storage;

    @Transactional
    public Source create(Source source) {
        var saved = repository.save(source);

        if (saved.getStatus() != SourceStatus.REGISTERED) {
            return saved;
        }

        if (saved.getType() == SourceType.TEXT) {
            storage.writeText(saved.getId(), saved.getContent());
        }
        announce(saved);
        return saved;
    }

    @Transactional
    public void register(Source source) {
        var changed = repository.changeStatus(
                source.getId(), SourceStatus.REGISTERED, Set.of(SourceStatus.PENDING_UPLOAD), Instant.now()
        );

        if (changed == 0) {
            return;
        }
        announce(source);
    }

    private void announce(Source source) {
        var event = new SourceRegistered(source.getId(), source.getNotebookId(), source.getContentType(), source.getUrl());
        outbox.save(OutboxEvent.builder()
                .topic(KafkaConfig.SOURCE_TOPIC)
                .messageKey(source.getId().toString())
                .type(SourceRegistered.class.getSimpleName())
                .payload(mapper.writeValueAsString(event))
                .build());
    }
}
