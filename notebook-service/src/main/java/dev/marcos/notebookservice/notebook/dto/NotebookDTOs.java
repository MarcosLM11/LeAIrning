package dev.marcos.notebookservice.notebook.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class NotebookDTOs {

    private NotebookDTOs() {
    }

    public record NotebookRequest(@NotBlank @Size(max = 200) String title) {
    }

    public record NotebookResponse(UUID id, String title, Instant createdAt) {
    }

}
