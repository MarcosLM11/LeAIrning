package dev.marcos.notebookservice.notebook;

import dev.marcos.notebookservice.event.EventDTOs.NotebookDeleted;
import dev.marcos.notebookservice.event.KafkaConfig;
import dev.marcos.notebookservice.outbox.OutboxEvent;
import dev.marcos.notebookservice.outbox.OutboxRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

@Service
@RequiredArgsConstructor
public class NotebookService {

    private final NotebookRepository repository;
    private final OutboxRepository outbox;
    private final JsonMapper mapper;

    public Page<Notebook> getNotebooks(String ownerId, Pageable pageable) {
        return repository.findByOwnerId(ownerId, pageable);
    }

    public Optional<Notebook> getNotebook(UUID id, String ownerId) {
        return repository.findByIdAndOwnerId(id, ownerId);
    }

    public Notebook createNotebook(Notebook notebook) {
        return repository.save(notebook);
    }

    public Optional<Notebook> updateNotebook(UUID id, String ownerId, Notebook changes) {
        return repository.findByIdAndOwnerId(id, ownerId).map(notebook -> {
            setIfPresent(changes.getTitle(), notebook::setTitle);
            setIfPresent(changes.getDescription(), notebook::setDescription);
            setIfPresent(changes.getEmoji(), notebook::setEmoji);
            setIfPresent(changes.getLanguage(), notebook::setLanguage);
            setIfPresent(changes.getTags(), notebook::setTags);
            return repository.save(notebook);
        });
    }

    @Transactional
    public void deleteNotebook(UUID id, String ownerId) {
        repository.findByIdAndOwnerId(id, ownerId).ifPresent(notebook -> {
            repository.delete(notebook);
            announceDeletion(notebook);
        });
    }

    private void announceDeletion(Notebook notebook) {
        var event = NotebookDeleted.of(notebook.getId(), notebook.getOwnerId());
        outbox.save(OutboxEvent.builder()
                .topic(KafkaConfig.NOTEBOOK_TOPIC)
                .messageKey(notebook.getId().toString())
                .type(event.type())
                .payload(mapper.writeValueAsString(event))
                .build());
    }

    private static <T> void setIfPresent(T value, Consumer<T> setter) {
        if (value != null) {
            setter.accept(value);
        }
    }
}
