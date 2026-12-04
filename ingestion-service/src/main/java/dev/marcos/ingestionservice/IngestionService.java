package dev.marcos.ingestionservice;

import dev.marcos.ingestionservice.EventDTOs.DocumentParsed;
import dev.marcos.ingestionservice.EventDTOs.SourceRegistered;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class IngestionService {

    private static final int CHUNK_TOKENS = 512;

    private final IngestionStorage storage;
    private final JsonMapper mapper;

    public DocumentParsed ingest(SourceRegistered event) {
        if (!"application/pdf".equals(event.contentType())) {
            throw new IllegalArgumentException("Unsupported content type: " + event.contentType());
        }
        var pdf = new ByteArrayResource(storage.readSource(event.sourceId()));
        // The reader pads words with spaces to mimic the page layout, which wastes tokens.
        var pages = new PagePdfDocumentReader(pdf).get()
                .stream()
                .map(page -> page.mutate().text(page.getText().replaceAll("[ \\t]+", " ").strip()).build())
                .toList();
        var chunks = TokenTextSplitter.builder()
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
        if (chunks.isEmpty()) {
            throw new IllegalArgumentException("The file has no extractable text");
        }
        var jsonl = chunks.stream()
                .map(mapper::writeValueAsString)
                .collect(Collectors.joining("\n"));
        var key = storage.writeParsed(event.sourceId(), jsonl);
        return new DocumentParsed(event.sourceId(), key, chunks.size());
    }
}
