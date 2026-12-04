package dev.marcos.ingestionservice.ingestion;

import java.util.UUID;

public class EventDTOs {

    public record SourceRegistered(
            UUID sourceId,
            UUID notebookId,
            String contentType,
            String url
    ) {
    }

    public record IngestionStarted(
            UUID sourceId,
            UUID notebookId,
            String pipelineVersion
    ) {
    }

    public record IngestionProgress(
            UUID sourceId,
            IngestionStage stage,
            int percent
    ) {
    }

    public record DocumentParsed(
            UUID sourceId,
            UUID notebookId,
            String contentKey,
            String contentSha256,
            int chunkCount,
            Integer pageCount,
            String language,
            String pipelineVersion
    ) {
    }

    public record IngestionFailed(
            UUID sourceId,
            String reason
    ) {
    }
}
