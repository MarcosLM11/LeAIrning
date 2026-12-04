package dev.marcos.sourceservice.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.UUID;

public class EventDTOs {

    public record SourceRegistered(
            UUID sourceId,
            UUID notebookId,
            String contentType,
            String url
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record NotebookEvent(
            String type,
            UUID notebookId,
            String ownerId
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record IngestionResult(
            String type,
            UUID sourceId
    ) {
    }
}
