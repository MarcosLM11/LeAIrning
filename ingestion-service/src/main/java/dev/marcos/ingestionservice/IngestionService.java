package dev.marcos.ingestionservice;

import dev.marcos.ingestionservice.EventDTOs.DocumentParsed;
import dev.marcos.ingestionservice.EventDTOs.IngestionProgress;
import dev.marcos.ingestionservice.EventDTOs.IngestionStarted;
import dev.marcos.ingestionservice.EventDTOs.SourceRegistered;
import lombok.RequiredArgsConstructor;
import org.apache.pdfbox.Loader;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class IngestionService {

    private static final int CHUNK_TOKENS = 512;
    private final IngestionStorage storage;
    private final JsonMapper mapper;
    private final IngestionJournal journal;
    private final IngestionPublisher publisher;
    private final LanguageIdentifier languages;

    public DocumentParsed ingest(SourceRegistered event) {
        var sourceId = event.sourceId();
        String hash = null;

        try {
            if (!"application/pdf".equals(event.contentType())) {
                throw new PermanentIngestionException("Unsupported content type: " + event.contentType());
            }

            var file = storage.readSource(sourceId);
            hash = sha256(file);
            var done = journal.succeededJob(sourceId, hash);

            if (done.isPresent()) {
                return stored(event, done.get());
            }

            publisher.publishProgress(sourceId, new IngestionStarted(sourceId, event.notebookId(), IngestionJournal.PIPELINE_VERSION));
            progress(sourceId, IngestionStage.DOWNLOADED);
            var pageCount = pageCount(file);
            var chunks = chunk(file);
            progress(sourceId, IngestionStage.CHUNKED);
            var jsonl = chunks.stream()
                    .map(mapper::writeValueAsString)
                    .collect(Collectors.joining("\n"));
            var key = storage.writeParsed(sourceId, IngestionJournal.PIPELINE_VERSION, jsonl);
            progress(sourceId, IngestionStage.STORED);

            var result = new DocumentParsed(
                    sourceId,
                    event.notebookId(),
                    key,
                    sha256(jsonl.getBytes(StandardCharsets.UTF_8)),
                    chunks.size(),
                    pageCount,
                    languages.identify(chunks.stream().map(Chunk::text).collect(Collectors.joining("\n"))),
                    IngestionJournal.PIPELINE_VERSION
            );

            journal.succeeded(hash, result);
            return result;
        } catch (RuntimeException e) {
            journal.failed(sourceId, hash, e);
            throw e;
        }
    }

    private static DocumentParsed stored(SourceRegistered event, IngestionJob job) {
        return new DocumentParsed(
                event.sourceId(),
                event.notebookId(),
                job.getContentKey(),
                job.getContentSha256(),
                job.getChunkCount(),
                job.getPageCount(),
                job.getLanguage(),
                job.getPipelineVersion()
        );
    }

    private void progress(UUID sourceId, IngestionStage stage) {
        publisher.publishProgress(sourceId, new IngestionProgress(sourceId, stage, stage.percent()));
    }

    private static int pageCount(byte[] file) {
        try (var document = Loader.loadPDF(file)) {
            return document.getNumberOfPages();
        } catch (IOException e) {
            throw new PermanentIngestionException("The PDF cannot be read", e);
        }
    }

    private List<Chunk> chunk(byte[] file) {
        List<Chunk> chunks;

        try {
            chunks = split(file);
        } catch (RuntimeException e) {
            throw new PermanentIngestionException("The PDF cannot be read", e);
        }

        if (chunks.isEmpty()) {
            throw new PermanentIngestionException("The file has no extractable text");
        }
        return chunks;
    }

    private List<Chunk> split(byte[] file) {
        var pages = new PagePdfDocumentReader(new ByteArrayResource(file)).get()
                .stream()
                .map(page -> page.mutate().text(page.getText().replaceAll("[ \\t]+", " ").strip()).build())
                .toList();

        return TokenTextSplitter.builder()
                .withChunkSize(CHUNK_TOKENS)
                .build()
                .apply(pages)
                .stream()
                .filter(document -> !document.getText().isBlank())
                .map(document -> new Chunk(
                        document.getText(),
                        (Integer) document.getMetadata().get(PagePdfDocumentReader.METADATA_START_PAGE_NUMBER)
                ))
                .toList();
    }

    private static String sha256(byte[] file) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(file));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
