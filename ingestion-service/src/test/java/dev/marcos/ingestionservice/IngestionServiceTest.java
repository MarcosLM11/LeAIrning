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
import java.util.Optional;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IngestionServiceTest {

    private final UUID id = UUID.randomUUID();
    private final JsonMapper mapper = JsonMapper.builder().build();

    @Mock
    private IngestionStorage storage;

    @Mock
    private IngestionJournal journal;

    @Test
    void writesOneChunkPerPageWithItsNumber() throws IOException {
        var service = new IngestionService(storage, mapper, journal);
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
        var service = new IngestionService(storage, mapper, journal);
        when(storage.readSource(id)).thenReturn(PdfFiles.withPages(""));

        assertThrows(PermanentIngestionException.class,
                () -> service.ingest(new SourceRegistered(id, "application/pdf")));
    }

    @Test
    void rejectsUnsupportedContentTypeWithoutReadingIt() {
        var service = new IngestionService(storage, mapper, journal);

        assertThrows(PermanentIngestionException.class,
                () -> service.ingest(new SourceRegistered(id, "text/plain")));
        verifyNoInteractions(storage);
    }

    @Test
    void treatsCorruptPdfAsPermanent() {
        var service = new IngestionService(storage, mapper, journal);
        when(storage.readSource(id)).thenReturn("not a pdf".getBytes());

        var failure = assertThrows(PermanentIngestionException.class,
                () -> service.ingest(new SourceRegistered(id, "application/pdf")));
        verify(journal).failed(eq(id), anyString(), eq(failure));
    }

    @Test
    void leavesStorageOutageRetryableAndRecordsIt() {
        var service = new IngestionService(storage, mapper, journal);
        var outage = new StorageException(new IllegalStateException("down"));
        when(storage.readSource(id)).thenThrow(outage);

        assertThrows(StorageException.class,
                () -> service.ingest(new SourceRegistered(id, "application/pdf")));
        verify(journal).failed(id, null, outage);
    }

    @Test
    void doesNotParseAgainAnAlreadyIngestedFile() {
        var service = new IngestionService(storage, mapper, journal);
        var job = IngestionJob.builder().contentKey("key").chunkCount(3).build();
        when(storage.readSource(id)).thenReturn("same file".getBytes());
        when(journal.succeededJob(eq(id), anyString())).thenReturn(Optional.of(job));

        var parsed = service.ingest(new SourceRegistered(id, "application/pdf"));

        assertEquals(new DocumentParsed(id, "key", 3), parsed);
        verify(storage, never()).writeParsed(eq(id), anyString());
    }
}
