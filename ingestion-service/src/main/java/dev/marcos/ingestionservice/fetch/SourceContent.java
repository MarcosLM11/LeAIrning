package dev.marcos.ingestionservice.fetch;

public record SourceContent(
        byte[] bytes,
        String contentType,
        String baseUrl
) {}