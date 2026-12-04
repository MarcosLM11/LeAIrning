package dev.marcos.ingestionservice;

import dev.marcos.ingestionservice.EventDTOs.DocumentParsed;
import dev.marcos.ingestionservice.EventDTOs.SourceRegistered;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class IngestionService {

    private static final int CHUNK_TOKENS = 512;

    private final IngestionStorage storage;
    private final JsonMapper mapper;
    private final IngestionJournal journal;

    public DocumentParsed ingest(SourceRegistered event) {
        String hash = null;

        try {
            if (!"application/pdf".equals(event.contentType())) {
                throw new PermanentIngestionException("Unsupported content type: " + event.contentType());
            }

            var file = storage.readSource(event.sourceId());
            hash = sha256(file);
            var done = journal.succeededJob(event.sourceId(), hash);

            if (done.isPresent()) {
                return new DocumentParsed(event.sourceId(), done.get().getContentKey(), done.get().getChunkCount());
            }

            var chunks = chunk(file);
            var jsonl = chunks.stream()
                    .map(mapper::writeValueAsString)
                    .collect(Collectors.joining("\n"));

            var key = storage.writeParsed(event.sourceId(), jsonl);
            journal.succeeded(event.sourceId(), hash, key, chunks.size());
            return new DocumentParsed(event.sourceId(), key, chunks.size());

        } catch (RuntimeException e) {
            journal.failed(event.sourceId(), hash, e);
            throw e;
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
