package dev.marcos.notebookservice.event;

import java.util.UUID;

public class EventDTOs {

    public record NotebookDeleted(
            String type,
            UUID notebookId,
            String ownerId
    ) {
        public static NotebookDeleted of(UUID notebookId, String ownerId) {
            return new NotebookDeleted(NotebookDeleted.class.getSimpleName(), notebookId, ownerId);
        }
    }
}
