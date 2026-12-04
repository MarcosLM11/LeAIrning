package dev.marcos.notebookservice.notebook;

import dev.marcos.notebookservice.outbox.OutboxRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.json.JsonMapper;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotebookServiceTest {

    @Mock
    private NotebookRepository repository;

    @Mock
    private OutboxRepository outbox;

    @Spy
    private JsonMapper mapper = JsonMapper.builder().build();

    @InjectMocks
    private NotebookService service;

    private final UUID id = UUID.randomUUID();

    @Test
    void updatesOnlyTheGivenFields() {
        var existing = Notebook.builder().id(id).ownerId("user").title("old").description("kept").tags(Set.of("a")).build();
        var changes = Notebook.builder().title("new").tags(Set.of()).build();
        when(repository.findByIdAndOwnerId(id, "user")).thenReturn(Optional.of(existing));
        when(repository.save(existing)).thenReturn(existing);

        var updated = service.updateNotebook(id, "user", changes).orElseThrow();

        assertEquals("new", updated.getTitle());
        assertEquals("kept", updated.getDescription());
        assertEquals(Set.of(), updated.getTags());
        assertEquals("user", updated.getOwnerId());
    }

    @Test
    void doesNotTouchNotebooksOfOthers() {
        when(repository.findByIdAndOwnerId(id, "user")).thenReturn(Optional.empty());

        assertTrue(service.updateNotebook(id, "user", new Notebook()).isEmpty());
        service.deleteNotebook(id, "user");

        verify(repository, never()).save(any(Notebook.class));
        verify(repository, never()).delete(any(Notebook.class));
        verifyNoInteractions(outbox);
    }
}
