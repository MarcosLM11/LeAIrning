package dev.marcos.ingestionservice;

public record Chunk(
        String text,
        Integer page
) {}