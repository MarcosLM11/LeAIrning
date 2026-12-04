package dev.marcos.ingestionservice;

public record SourceContent(
        byte[] bytes,
        String contentType,
        String baseUrl
) {}