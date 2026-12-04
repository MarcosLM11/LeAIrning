package dev.marcos.ingestionservice;

import java.util.UUID;

public class EventDTOs {

    public record SourceRegistered(
            UUID sourceId,
            String contentType
    ) {
    }

    public record DocumentParsed(
            UUID sourceId,
            String contentKey,
            int chunkCount
    ) {
    }

    public record IngestionFailed(
            UUID sourceId,
            String reason
    ) {
    }
}
