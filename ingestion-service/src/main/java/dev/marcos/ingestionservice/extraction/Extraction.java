package dev.marcos.ingestionservice.extraction;

import org.springframework.ai.document.Document;
import java.util.List;

public record Extraction(
        List<Document> documents,
        Integer pageCount
) {}