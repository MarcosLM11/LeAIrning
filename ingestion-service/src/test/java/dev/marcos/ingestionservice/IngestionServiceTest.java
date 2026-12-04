package dev.marcos.ingestionservice;

import dev.marcos.ingestionservice.EventDTOs.DocumentParsed;
import dev.marcos.ingestionservice.EventDTOs.SourceRegistered;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.json.JsonMapper;
import java.io.IOException;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IngestionServiceTest {

    private final UUID id = UUID.randomUUID();
    private final JsonMapper mapper = JsonMapper.builder().build();

    @Mock
    private IngestionStorage storage;

    @Test
    void writesOneChunkPerPageWithItsNumber() throws IOException {
        var service = new IngestionService(storage, mapper);
        when(storage.readSource(id)).thenReturn(PdfFiles.withPages("First page", "Second page"));
        when(storage.writeParsed(eq(id), anyString())).thenReturn("key");

        var parsed = service.ingest(new SourceRegistered(id, "application/pdf"));

        var jsonl = ArgumentCaptor.forClass(String.class);
        verify(storage).writeParsed(eq(id), jsonl.capture());
        var chunks = jsonl.getValue().lines().map(line -> mapper.readValue(line, Chunk.class)).toList();
        assertEquals(new DocumentParsed(id, "key", 2), parsed);
        assertEquals(2, chunks.get(1).page());
        assertEquals("Second page", chunks.get(1).text().strip());
    }

    @Test
    void rejectsFileWithoutText() throws IOException {
        var service = new IngestionService(storage, mapper);
        when(storage.readSource(id)).thenReturn(PdfFiles.withPages(""));

        assertThrows(IllegalArgumentException.class,
                () -> service.ingest(new SourceRegistered(id, "application/pdf")));
    }

    @Test
    void rejectsUnsupportedContentTypeWithoutReadingIt() {
        var service = new IngestionService(storage, mapper);

        assertThrows(IllegalArgumentException.class,
                () -> service.ingest(new SourceRegistered(id, "text/plain")));
        verifyNoInteractions(storage);
    }
}
