package dev.marcos.ingestionservice.ingestion;

import dev.marcos.ingestionservice.extraction.Chunk;
import dev.marcos.ingestionservice.extraction.Extraction;
import dev.marcos.ingestionservice.extraction.DocumentExtractor;
import dev.marcos.ingestionservice.extraction.LanguageIdentifier;
import dev.marcos.ingestionservice.fetch.SourceContent;
import dev.marcos.ingestionservice.fetch.PageRenderer;
import dev.marcos.ingestionservice.fetch.UrlFetcher;
import dev.marcos.ingestionservice.job.IngestionJob;
import dev.marcos.ingestionservice.job.IngestionJournal;
import dev.marcos.ingestionservice.storage.IngestionStorage;
import dev.marcos.ingestionservice.ingestion.EventDTOs.DocumentParsed;
import dev.marcos.ingestionservice.ingestion.EventDTOs.IngestionProgress;
import dev.marcos.ingestionservice.ingestion.EventDTOs.IngestionStarted;
import dev.marcos.ingestionservice.ingestion.EventDTOs.SourceRegistered;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;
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
    private final DocumentExtractor extractor;
    private final UrlFetcher fetcher;
    private final PageRenderer renderer;

    public DocumentParsed ingest(SourceRegistered event) {
        var sourceId = event.sourceId();
        String hash = null;

        try {
            var content = content(event);
            hash = sha256(content.bytes());
            var done = journal.succeededJob(sourceId, hash);

            if (done.isPresent()) {
                return stored(event, done.get());
            }

            publisher.publishProgress(sourceId, new IngestionStarted(sourceId, event.notebookId(), IngestionJournal.PIPELINE_VERSION));
            progress(sourceId, IngestionStage.DOWNLOADED);
            var extraction = extract(content, event.url() != null);
            var chunks = chunk(extraction);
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
                    extraction.pageCount(),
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

    private SourceContent content(SourceRegistered event) {
        if (event.url() != null) {
            var download = fetcher.fetch(event.url());
            storage.writeSource(event.sourceId(), download);
            return download;
        }

        if (!extractor.supports(event.contentType())) {
            throw new PermanentIngestionException("Unsupported content type: " + event.contentType());
        }
        return new SourceContent(storage.readSource(event.sourceId()), event.contentType(), null);
    }

    private Extraction extract(SourceContent content, boolean downloaded) {
        var extraction = extractor.extract(content);

        if (!downloaded || !extractor.isHtml(content.contentType()) || !extractor.isNearlyEmpty(extraction)) {
            return extraction;
        }
        return extractor.extract(renderer.render(content.baseUrl()));
    }

    private List<Chunk> chunk(Extraction extraction) {
        var documents = extraction.documents()
                .stream()
                .map(document -> document.mutate().text(normalize(document.getText())).build())
                .toList();

        var chunks = TokenTextSplitter.builder()
                .withChunkSize(CHUNK_TOKENS)
                .withMinChunkLengthToEmbed(0)
                .build()
                .apply(documents)
                .stream()
                .filter(document -> !document.getText().isBlank())
                .map(document -> new Chunk(
                        document.getText(),
                        (Integer) document.getMetadata().get(PagePdfDocumentReader.METADATA_START_PAGE_NUMBER)
                ))
                .toList();

        if (chunks.isEmpty()) {
            throw new PermanentIngestionException("The document has no extractable text");
        }
        return chunks;
    }

    private static String normalize(String text) {
        return text.replaceAll("[ \\t\\x0B\\f\\r\u00a0]+", " ").replaceAll(" ?\\n[ \\n]*\\n ?", "\n\n").strip();
    }

    private static String sha256(byte[] file) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(file));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
