package dev.marcos.ingestionservice.ingestion;

import dev.marcos.ingestionservice.PdfFiles;
import dev.marcos.ingestionservice.extraction.Chunk;
import dev.marcos.ingestionservice.extraction.DocumentExtractor;
import dev.marcos.ingestionservice.extraction.LanguageIdentifier;
import dev.marcos.ingestionservice.fetch.SourceContent;
import dev.marcos.ingestionservice.fetch.PageRenderer;
import dev.marcos.ingestionservice.fetch.UrlFetcher;
import dev.marcos.ingestionservice.job.IngestionJob;
import dev.marcos.ingestionservice.job.IngestionJournal;
import dev.marcos.ingestionservice.storage.StorageException;
import dev.marcos.ingestionservice.storage.IngestionStorage;
import dev.marcos.ingestionservice.ingestion.EventDTOs.DocumentParsed;
import dev.marcos.ingestionservice.ingestion.EventDTOs.IngestionProgress;
import dev.marcos.ingestionservice.ingestion.EventDTOs.SourceRegistered;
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
import static org.junit.jupiter.api.Assertions.assertNull;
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
    private final UUID notebookId = UUID.randomUUID();
    private final JsonMapper mapper = JsonMapper.builder().build();

    @Mock
    private IngestionStorage storage;

    @Mock
    private IngestionJournal journal;

    @Mock
    private IngestionPublisher publisher;

    @Mock
    private LanguageIdentifier languages;

    @Mock
    private UrlFetcher fetcher;

    @Mock
    private PageRenderer renderer;

    @Test
    void writesOneChunkPerPageWithItsNumber() throws IOException {
        var service = new IngestionService(storage, mapper, journal, publisher, languages, new DocumentExtractor(), fetcher, renderer);
        when(storage.readSource(id)).thenReturn(PdfFiles.withPages("First page", "Second page", ""));
        when(storage.writeParsed(eq(id), anyString(), anyString())).thenReturn("key");

        var parsed = service.ingest(new SourceRegistered(id, notebookId, "application/pdf", null));

        var jsonl = ArgumentCaptor.forClass(String.class);
        verify(storage).writeParsed(eq(id), anyString(), jsonl.capture());
        var chunks = jsonl.getValue().lines().map(line -> mapper.readValue(line, Chunk.class)).toList();
        assertEquals(notebookId, parsed.notebookId());
        assertEquals(2, parsed.chunkCount());
        assertEquals(3, parsed.pageCount());
        assertEquals(64, parsed.contentSha256().length());
        verify(publisher).publishProgress(id, new IngestionProgress(id, IngestionStage.STORED, 90));
        assertEquals(2, chunks.get(1).page());
        assertEquals("Second page", chunks.get(1).text().strip());
    }

    @Test
    void rejectsFileWithoutText() throws IOException {
        var service = new IngestionService(storage, mapper, journal, publisher, languages, new DocumentExtractor(), fetcher, renderer);
        when(storage.readSource(id)).thenReturn(PdfFiles.withPages(""));

        assertThrows(PermanentIngestionException.class,
                () -> service.ingest(new SourceRegistered(id, notebookId, "application/pdf", null)));
    }

    @Test
    void rejectsUnsupportedContentTypeWithoutReadingIt() {
        var service = new IngestionService(storage, mapper, journal, publisher, languages, new DocumentExtractor(), fetcher, renderer);

        assertThrows(PermanentIngestionException.class,
                () -> service.ingest(new SourceRegistered(id, notebookId, "image/png", null)));
        verifyNoInteractions(storage);
    }

    @Test
    void treatsCorruptPdfAsPermanent() {
        var service = new IngestionService(storage, mapper, journal, publisher, languages, new DocumentExtractor(), fetcher, renderer);
        when(storage.readSource(id)).thenReturn("not a pdf".getBytes());

        var failure = assertThrows(PermanentIngestionException.class,
                () -> service.ingest(new SourceRegistered(id, notebookId, "application/pdf", null)));
        verify(journal).failed(eq(id), anyString(), eq(failure));
    }

    @Test
    void leavesStorageOutageRetryableAndRecordsIt() {
        var service = new IngestionService(storage, mapper, journal, publisher, languages, new DocumentExtractor(), fetcher, renderer);
        var outage = new StorageException(new IllegalStateException("down"));
        when(storage.readSource(id)).thenThrow(outage);

        assertThrows(StorageException.class,
                () -> service.ingest(new SourceRegistered(id, notebookId, "application/pdf", null)));
        verify(journal).failed(id, null, outage);
    }

    @Test
    void doesNotParseAgainAnAlreadyIngestedFile() {
        var service = new IngestionService(storage, mapper, journal, publisher, languages, new DocumentExtractor(), fetcher, renderer);
        var job = IngestionJob.builder()
                .contentKey("key")
                .contentSha256("sha")
                .chunkCount(3)
                .pageCount(4)
                .language("es")
                .pipelineVersion("3")
                .build();
        when(storage.readSource(id)).thenReturn("same file".getBytes());
        when(journal.succeededJob(eq(id), anyString())).thenReturn(Optional.of(job));

        var parsed = service.ingest(new SourceRegistered(id, notebookId, "application/pdf", null));

        assertEquals(new DocumentParsed(id, notebookId, "key", "sha", 3, 4, "es", "3"), parsed);
        verifyNoInteractions(publisher);
        verify(storage, never()).writeParsed(eq(id), anyString(), anyString());
    }

    @Test
    void keepsTheDownloadedOriginalAndDoesNotRenderAReadablePage() {
        var service = new IngestionService(storage, mapper, journal, publisher, languages, new DocumentExtractor(), fetcher, renderer);
        var url = "https://example.org";
        var page = new SourceContent(("<p>" + "Hello world. ".repeat(30) + "</p>").getBytes(), "text/html", url);
        when(fetcher.fetch(url)).thenReturn(page);
        when(storage.writeParsed(eq(id), anyString(), anyString())).thenReturn("key");

        var parsed = service.ingest(new SourceRegistered(id, notebookId, null, url));

        assertNull(parsed.pageCount());
        verify(storage).writeSource(id, page);
        verify(storage, never()).readSource(id);
        verifyNoInteractions(renderer);
    }

    @Test
    void rendersAPageThatIsEmptyWithoutJavaScript() {
        var service = new IngestionService(storage, mapper, journal, publisher, languages, new DocumentExtractor(), fetcher, renderer);
        var url = "https://example.org";
        when(fetcher.fetch(url)).thenReturn(new SourceContent("<div id='app'></div>".getBytes(), "text/html", url));
        when(renderer.render(url)).thenReturn(new SourceContent("<p>Drawn by a script</p>".getBytes(), "text/html", url));
        when(storage.writeParsed(eq(id), anyString(), anyString())).thenReturn("key");

        var parsed = service.ingest(new SourceRegistered(id, notebookId, null, url));

        assertEquals(1, parsed.chunkCount());
    }
}
