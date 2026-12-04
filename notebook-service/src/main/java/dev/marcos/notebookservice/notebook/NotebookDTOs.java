package dev.marcos.notebookservice.notebook;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import org.springframework.security.oauth2.jwt.Jwt;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class NotebookDTOs {

    @Builder
    public record NotebookResponse(
            UUID id,
            String title,
            String description,
            String emoji,
            String language,
            Set<String> tags,
            Instant createdAt,
            Instant updatedAt
    ) {
        public static NotebookResponse toResponse(Notebook notebook) {
            return NotebookResponse.builder()
                    .id(notebook.getId())
                    .title(notebook.getTitle())
                    .description(notebook.getDescription())
                    .emoji(notebook.getEmoji())
                    .language(notebook.getLanguage())
                    .tags(notebook.getTags())
                    .createdAt(notebook.getCreatedAt())
                    .updatedAt(notebook.getUpdatedAt())
                    .build();
        }
    }

    public record NotebookRequest(
            @NotBlank @Size(max = 200) String title,
            @Size(max = 2000) String description,
            @Size(max = 16) String emoji,
            @Size(max = 35) String language,
            @Size(max = 20) Set<@NotBlank @Size(max = 50) String> tags
    ) {
        public static Notebook toNotebook(NotebookRequest request, Jwt jwt) {
            return Notebook.builder()
                    .ownerId(jwt.getSubject())
                    .title(request.title())
                    .description(request.description())
                    .emoji(request.emoji())
                    .language(request.language())
                    .tags(request.tags() == null ? new HashSet<>() : new HashSet<>(request.tags()))
                    .build();
        }
    }

    public record NotebookUpdateRequest(
            @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Size(max = 200) String title,
            @Size(max = 2000) String description,
            @Size(max = 16) String emoji,
            @Size(max = 35) String language,
            @Size(max = 20) Set<@NotBlank @Size(max = 50) String> tags
    ) {
        public static Notebook toChanges(NotebookUpdateRequest request) {
            return Notebook.builder()
                    .title(request.title())
                    .description(request.description())
                    .emoji(request.emoji())
                    .language(request.language())
                    .tags(request.tags() == null ? null : new HashSet<>(request.tags()))
                    .build();
        }
    }
}
