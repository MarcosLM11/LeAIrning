package dev.marcos.sourceservice;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.UUID;

public class EventDTOs {

    public record SourceRegistered(
            UUID sourceId,
            String contentType
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record IngestionResult(
            UUID sourceId
    ) {
    }
}
