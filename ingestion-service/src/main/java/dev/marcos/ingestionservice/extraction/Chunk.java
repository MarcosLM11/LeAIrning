package dev.marcos.ingestionservice.extraction;

public record Chunk(
        String text,
        Integer page
) {}