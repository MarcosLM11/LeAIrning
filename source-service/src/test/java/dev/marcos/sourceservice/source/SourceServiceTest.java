package dev.marcos.sourceservice.source;

import dev.marcos.sourceservice.notebook.NotebookClient;
import dev.marcos.sourceservice.storage.SourceStorage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.UUID;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SourceServiceTest {

    private final UUID id = UUID.randomUUID();

    @Mock
    private SourceRepository repository;

    @Mock
    private NotebookClient notebooks;

    @Mock
    private SourceStorage storage;

    @Mock
    private SourceRegistrar registrar;

    @InjectMocks
    private SourceService service;

    @Test
    void removesWhatIngestionWroteAfterTheSourceWasDeleted() {
        service.documentParsed(id);

        verify(storage).deleteAll(id);
    }

    @Test
    void keepsChunksWhenARepeatedEventChangesNothing() {
        when(repository.changeStatus(eq(id), eq(SourceStatus.INDEXING), any(), any())).thenReturn(0);
        when(repository.existsById(id)).thenReturn(true);

        service.documentParsed(id);

        verifyNoInteractions(storage);
    }
}
